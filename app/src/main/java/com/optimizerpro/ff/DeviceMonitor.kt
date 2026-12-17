package com.optimizerpro.ff

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs

/** Valores reais lidos do aparelho no momento da chamada. Nada aqui é estimado ou inventado. */
data class DeviceStats(
    val ramTotal: Long,
    val ramAvailable: Long,
    val lowMemory: Boolean,
    val storageTotal: Long,
    val storageFree: Long,
    val batteryPercent: Int,          // -1 se indisponível
    val batteryTempC: Float,          // NaN se indisponível
    val charging: Boolean,
    val androidRelease: String,
    val sdk: Int,
    val manufacturer: String,
    val model: String,
    val cpuCores: Int,
    val abi: String
) {
    val ramUsedPercent: Int
        get() = if (ramTotal > 0) (((ramTotal - ramAvailable) * 100) / ramTotal).toInt() else 0

    val storageUsedPercent: Int
        get() = if (storageTotal > 0) (((storageTotal - storageFree) * 100) / storageTotal).toInt() else 0
}

object DeviceMonitor {

    fun read(context: Context): DeviceStats {
        val app = context.applicationContext

        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }

        val stat = StatFs(Environment.getDataDirectory().path)

        val battery: Intent? = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val tempRaw = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val temp = if (tempRaw == Int.MIN_VALUE) Float.NaN else tempRaw / 10f
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return DeviceStats(
            ramTotal = mem.totalMem,
            ramAvailable = mem.availMem,
            lowMemory = mem.lowMemory,
            storageTotal = stat.totalBytes,
            storageFree = stat.availableBytes,
            batteryPercent = percent,
            batteryTempC = temp,
            charging = charging,
            androidRelease = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "?"
        )
    }
}
