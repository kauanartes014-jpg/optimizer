package com.optimizerpro.ff

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Detecta e abre o Free Fire instalado no aparelho (nunca abre páginas da internet). */
object GameLauncher {

    const val PACKAGE = "com.dts.freefireth"

    fun isInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(PACKAGE) != null

    @Suppress("DEPRECATION")
    fun versionName(context: Context): String? = try {
        context.packageManager.getPackageInfo(PACKAGE, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** Abre o jogo. Se não estiver instalado, mostra uma mensagem informativa. */
    fun launch(activity: Activity) {
        val intent = activity.packageManager.getLaunchIntentForPackage(PACKAGE)
        if (intent == null) {
            showNotInstalled(activity)
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            activity.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            showNotInstalled(activity)
        }
    }

    private fun showNotInstalled(activity: Activity) {
        if (activity.isFinishing) return
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.not_installed_title)
            .setMessage(R.string.not_installed_msg)
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    /** Texto de status mostrado nas telas. */
    fun statusText(context: Context): String {
        if (!isInstalled(context)) return context.getString(R.string.not_installed_title)
        val v = versionName(context)
        return if (v != null) "Free Fire instalado · v$v" else "Free Fire instalado"
    }
}
