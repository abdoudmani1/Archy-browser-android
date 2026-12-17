package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import com.example.model.BrowserSettings
import com.example.model.EXTREME_MIN_RAM_PER_TAB_MB
import com.example.model.MemoryProfile
import com.example.model.RamTelemetry

object RamMonitor {

    fun getSystemTotalRamMb(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return 4096
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return (info.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(512)
    }

    fun recommendProfile(context: Context): MemoryProfile {
        val totalMb = getSystemTotalRamMb(context)
        return when {
            totalMb <= 4608 -> MemoryProfile.EXTREME_4GB
            totalMb <= 9216 -> MemoryProfile.BALANCED_8GB
            else -> MemoryProfile.PERFORMANCE_16GB
        }
    }

    fun readTelemetry(
        context: Context,
        settings: BrowserSettings,
        tabCount: Int,
    ): RamTelemetry {
        val pssInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(pssInfo)
        val appPssMb = (pssInfo.totalPss / 1024).coerceAtLeast(1)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val sysInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(sysInfo)

        val totalMb = (sysInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        val availMb = (sysInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val usedMb = (totalMb - availMb).coerceAtLeast(0)

        val effectiveCapMb = when (settings.memoryProfile) {
            MemoryProfile.EXTREME_4GB -> settings.extremeRamCapMb
            MemoryProfile.BALANCED_8GB -> (totalMb * 0.45f).toInt().coerceIn(2048, 4096)
            MemoryProfile.PERFORMANCE_16GB -> (totalMb * 0.65f).toInt().coerceAtLeast(4096)
        }

        val safeTabCount = tabCount.coerceAtLeast(1)
        val perTabBudgetMb = effectiveCapMb / safeTabCount

        return RamTelemetry(
            appPssMb = appPssMb,
            systemUsedMb = usedMb,
            systemAvailMb = availMb,
            systemTotalMb = totalMb,
            perTabBudgetMb = perTabBudgetMb,
            effectiveCapMb = effectiveCapMb,
            tabCount = safeTabCount,
        )
    }

    fun canOpenNewTab(
        currentTabCount: Int,
        settings: BrowserSettings,
        telemetry: RamTelemetry,
    ): Boolean {
        if (settings.memoryProfile != MemoryProfile.EXTREME_4GB) {
            return true
        }
        val bareMin = settings.bareMinTabMb.coerceAtLeast(150)
        val nextCount = currentTabCount + 1
        val perTabAfterAdd = settings.extremeRamCapMb / nextCount
        val projectedAppRam = telemetry.appPssMb + bareMin
        return perTabAfterAdd >= bareMin &&
            projectedAppRam <= settings.extremeRamCapMb
    }
}
