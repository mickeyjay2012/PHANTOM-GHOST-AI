package com.phantomghost.ai.brain

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import java.io.File

/**
 * Reads basic device capabilities for model-fit assessment.
 *
 * This reports hardware and storage facts only. It does not infer that a model
 * will run well, and it does not claim any inference runtime is installed.
 */
class AndroidDeviceCapabilityProvider(
    context: Context,
    private val runtimeIds: Set<String> = emptySet()
) {
    private val appContext = context.applicationContext

    fun snapshot(): DeviceCapabilitySnapshot {
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE)
            as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)

        val totalRam = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            memoryInfo.totalMem.coerceAtLeast(0L)
        } else {
            0L
        }
        val availableRam = memoryInfo.availMem.coerceAtLeast(0L)

        val storageRoot: File = appContext.filesDir
        val freeStorage = runCatching {
            StatFs(storageRoot.absolutePath).availableBytes
        }.getOrDefault(0L)

        val label = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { null }

        return DeviceCapabilitySnapshot(
            totalRamBytes = totalRam,
            availableRamBytes = availableRam,
            freeStorageBytes = freeStorage,
            supportedRuntimeIds = runtimeIds,
            deviceLabel = label
        )
    }
}
