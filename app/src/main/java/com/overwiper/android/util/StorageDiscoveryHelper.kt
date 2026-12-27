package com.overwiper.android.util

import android.content.Context
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.overwiper.android.model.StorageTarget
import com.overwiper.android.model.StorageType

object StorageDiscoveryHelper {

    fun getAvailableStorageTargets(context: Context): List<StorageTarget> {
        val targets = mutableListOf<StorageTarget>()

        // 1. Internal Flash Storage (App internal files directory)
        val internalDir = context.filesDir
        val internalStat = runCatching { StatFs(internalDir.absolutePath) }.getOrNull()
        if (internalStat != null) {
            val total = internalStat.blockCountLong * internalStat.blockSizeLong
            val avail = internalStat.availableBlocksLong * internalStat.blockSizeLong
            targets.add(
                StorageTarget(
                    id = "internal_flash",
                    name = "Internal Flash Storage",
                    type = StorageType.INTERNAL_FLASH,
                    directory = internalDir,
                    totalBytes = total,
                    availableBytes = avail,
                    isRemovable = false
                )
            )
        }

        // 2. Removable External Storage / SD Cards (via ContextCompat.getExternalFilesDirs)
        val externalDirs = ContextCompat.getExternalFilesDirs(context, null)
        var sdCardIndex = 1
        for (dir in externalDirs) {
            if (dir != null && Environment.isExternalStorageRemovable(dir)) {
                val stat = runCatching { StatFs(dir.absolutePath) }.getOrNull()
                if (stat != null) {
                    val total = stat.blockCountLong * stat.blockSizeLong
                    val avail = stat.availableBlocksLong * stat.blockSizeLong
                    targets.add(
                        StorageTarget(
                            id = "sd_card_$sdCardIndex",
                            name = if (sdCardIndex == 1) "MicroSD / External Card" else "External Storage $sdCardIndex",
                            type = StorageType.EXTERNAL_SD_CARD,
                            directory = dir,
                            totalBytes = total,
                            availableBytes = avail,
                            isRemovable = true
                        )
                    )
                    sdCardIndex++
                }
            }
        }

        return targets
    }
}
