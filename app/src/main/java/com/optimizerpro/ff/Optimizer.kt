package com.optimizerpro.ff

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.text.format.Formatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

enum class Status { DONE, INFO, WARN, SKIPPED }

data class ReportItem(val title: String, val detail: String, val status: Status)

data class OptimizerOptions(val killBackground: Boolean, val cleanCache: Boolean)

data class OptimizationReport(
    val items: List<ReportItem>,
    val ramBefore: Long,
    val ramAfter: Long,
    val durationMs: Long
)

/**
 * Otimizações reais e seguras, sem root. Cada etapa relata apenas o que de fato aconteceu:
 *  1. Pede ao Android para encerrar processos em segundo plano de apps de terceiros
 *     (ActivityManager.killBackgroundProcesses).
 *  2. Mede a RAM livre antes e depois (o ganho pode ser zero, e isso é informado).
 *  3. Limpa o cache do próprio app.
 *  4. Diagnóstico: economia de bateria, temperatura, espaço livre, estado do Free Fire.
 */
object Optimizer {

    /** [onProgress] é chamado sempre no contexto de quem chamou [run] (thread principal). */
    suspend fun run(
        context: Context,
        options: OptimizerOptions,
        onProgress: (percent: Int, label: String) -> Unit
    ): OptimizationReport {
        val app = context.applicationContext
        val started = SystemClock.elapsedRealtime()
        val items = mutableListOf<ReportItem>()

        onProgress(5, "Medindo memória…")
        val ramBefore = withContext(Dispatchers.Default) { DeviceMonitor.read(app).ramAvailable }

        // 1) Processos em segundo plano
        if (options.killBackground) {
            onProgress(20, "Encerrando apps em segundo plano…")
            items += withContext(Dispatchers.Default) { killBackgroundApps(app) }
            onProgress(50, "Aguardando o sistema liberar memória…")
            delay(1500) // tempo real para o Android recuperar a memória antes da nova medição
        } else {
            items += ReportItem(
                "Apps em segundo plano",
                "Desativado nas configurações.",
                Status.SKIPPED
            )
        }

        // 2) RAM depois
        onProgress(65, "Medindo memória novamente…")
        val ramAfter = withContext(Dispatchers.Default) { DeviceMonitor.read(app).ramAvailable }
        if (options.killBackground) {
            items += ramReport(app, ramBefore, ramAfter)
        }

        // 3) Cache próprio
        if (options.cleanCache) {
            onProgress(78, "Limpando cache do app…")
            items += withContext(Dispatchers.IO) { cleanOwnCache(app) }
        } else {
            items += ReportItem(
                "Cache do app",
                "Desativado nas configurações.",
                Status.SKIPPED
            )
        }

        // 4) Diagnóstico
        onProgress(90, "Verificando o aparelho…")
        items += withContext(Dispatchers.Default) { diagnostics(app) }

        onProgress(100, "Concluído")
        return OptimizationReport(
            items = items,
            ramBefore = ramBefore,
            ramAfter = ramAfter,
            durationMs = SystemClock.elapsedRealtime() - started
        )
    }

    // ---------------------------------------------------------------- etapa 1

    @Suppress("DEPRECATION")
    private fun killBackgroundApps(ctx: Context): ReportItem {
        val pm = ctx.packageManager
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val protectedPkgs = protectedPackages(ctx)
        val launchable = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        ).map { it.activityInfo.packageName }.distinct()

        var requested = 0
        for (pkg in launchable) {
            if (pkg in protectedPkgs) continue
            val info = try {
                pm.getApplicationInfo(pkg, 0)
            } catch (e: Exception) {
                continue
            }
            // Nunca mexe em apps do sistema.
            if (info.flags and ApplicationInfo.FLAG_SYSTEM != 0) continue
            try {
                am.killBackgroundProcesses(pkg)
                requested++
            } catch (e: SecurityException) {
                // Sem permissão para este pacote: simplesmente não conta.
            }
        }

        return if (requested == 0) {
            ReportItem(
                "Apps em segundo plano",
                "Nenhum app de terceiros elegível foi encontrado.",
                Status.INFO
            )
        } else {
            ReportItem(
                "Apps em segundo plano",
                "Pedido de encerramento enviado ao Android para $requested app(s) de terceiros. " +
                    "O sistema só encerra o que realmente está em segundo plano e alguns apps podem reiniciar sozinhos. " +
                    "Apps do sistema, launcher, teclado e Free Fire foram preservados.",
                Status.DONE
            )
        }
    }

    private fun protectedPackages(ctx: Context): Set<String> {
        val result = mutableSetOf(ctx.packageName, GameLauncher.PACKAGE)

        // Launcher (tela inicial) padrão
        val home = ctx.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
        )
        home?.activityInfo?.packageName?.let { result += it }

        // Teclado padrão (formato "pacote/classe")
        Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')
            ?.takeIf { it.isNotBlank() }
            ?.let { result += it }

        return result
    }

    // ---------------------------------------------------------------- etapa 2

    private fun ramReport(ctx: Context, before: Long, after: Long): ReportItem {
        val delta = after - before
        val sign = if (delta >= 0) "+" else "−"
        val deltaText = "$sign${Formatter.formatShortFileSize(ctx, abs(delta))}"
        val b = Formatter.formatShortFileSize(ctx, before)
        val a = Formatter.formatShortFileSize(ctx, after)
        val detail = "RAM livre: $b → $a ($deltaText), medido antes e depois."
        return if (delta >= MIN_RELEVANT_RAM_GAIN) {
            ReportItem("Memória liberada", detail, Status.DONE)
        } else {
            ReportItem(
                "Memória livre sem mudança relevante",
                "$detail Isso é normal quando há pouco para liberar ou o Android reocupou a memória.",
                Status.INFO
            )
        }
    }

    // ---------------------------------------------------------------- etapa 3

    private fun cleanOwnCache(ctx: Context): ReportItem {
        var freed = 0L
        val dirs = listOfNotNull(ctx.cacheDir, ctx.externalCacheDir)
        for (dir in dirs) {
            dir.listFiles()?.forEach { f ->
                val size = sizeOf(f)
                if (f.deleteRecursively()) freed += size
            }
        }
        return if (freed > 0) {
            ReportItem(
                "Cache do app limpo",
                "${Formatter.formatShortFileSize(ctx, freed)} removidos. Apenas o cache do próprio OPTIMIZER PRO FF; dados de outros apps não são tocados.",
                Status.DONE
            )
        } else {
            ReportItem(
                "Cache do app",
                "O cache do próprio app já estava vazio. Dados de outros apps não são tocados.",
                Status.INFO
            )
        }
    }

    private fun sizeOf(file: File): Long =
        if (file.isFile) file.length() else file.listFiles()?.sumOf { sizeOf(it) } ?: 0L

    // ---------------------------------------------------------------- etapa 4

    private fun diagnostics(ctx: Context): List<ReportItem> {
        val out = mutableListOf<ReportItem>()
        val stats = DeviceMonitor.read(ctx)
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager

        // Economia de bateria
        if (pm.isPowerSaveMode) {
            out += ReportItem(
                "Economia de bateria ativada",
                "Ela pode limitar o desempenho do processador. Desative-a em Modo Gamer › Atalhos do sistema para jogar.",
                Status.WARN
            )
        } else {
            out += ReportItem("Economia de bateria", "Desativada.", Status.INFO)
        }

        // Temperatura / estado térmico
        val thermalWarn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
        } else false
        val hot = !stats.batteryTempC.isNaN() && stats.batteryTempC >= HOT_BATTERY_C
        val tempText = if (stats.batteryTempC.isNaN()) "indisponível" else "%.1f °C".format(stats.batteryTempC)
        if (thermalWarn || hot) {
            out += ReportItem(
                "Aparelho quente",
                "Bateria a $tempText. Aparelhos quentes reduzem a velocidade para se proteger; deixe esfriar antes de jogar.",
                Status.WARN
            )
        } else {
            out += ReportItem("Temperatura", "Bateria a $tempText. Sem alerta térmico.", Status.INFO)
        }

        // Armazenamento
        val freePct = if (stats.storageTotal > 0) (stats.storageFree * 100 / stats.storageTotal).toInt() else 100
        val freeText = Formatter.formatShortFileSize(ctx, stats.storageFree)
        if (freePct < 10) {
            out += ReportItem(
                "Pouco armazenamento livre",
                "Apenas $freeText livres ($freePct%). Libere espaço apagando seus próprios arquivos e apps que não usa.",
                Status.WARN
            )
        } else {
            out += ReportItem("Armazenamento", "$freeText livres ($freePct%).", Status.INFO)
        }

        // Free Fire
        out += if (GameLauncher.isInstalled(ctx)) {
            ReportItem("Free Fire", GameLauncher.statusText(ctx) + ". Pronto para abrir.", Status.INFO)
        } else {
            ReportItem(
                "Free Fire não encontrado",
                "O pacote ${GameLauncher.PACKAGE} não está instalado neste aparelho.",
                Status.WARN
            )
        }
        return out
    }

    private const val MIN_RELEVANT_RAM_GAIN = 50L * 1024 * 1024 // 50 MB
    private const val HOT_BATTERY_C = 42f
}
