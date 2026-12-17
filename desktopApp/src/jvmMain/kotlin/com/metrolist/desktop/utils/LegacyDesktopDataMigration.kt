/*
 * Noctone Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.utils

import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.OsUtil
import com.metrolist.shared.utils.XdgUtils
import java.io.File

/**
 * One-time move of pre-rename desktop data from the legacy "metrolist" roots to
 * the "noctone" roots, so existing installs keep their database, downloads,
 * backups and settings. Runs before anything else touches those directories.
 * Best-effort: a failed move is logged and retried on the next launch because
 * the legacy directory is left in place.
 */
internal object LegacyDesktopDataMigration {
    fun migrate() {
        runCatching {
            val userHome = File(System.getProperty("user.home"))
            val roots =
                buildList {
                    add(File(XdgUtils.getXdgDataHome(), "metrolist") to File(XdgUtils.getXdgDataHome(), "noctone"))
                    add(File(XdgUtils.getXdgCacheHome(), "metrolist") to File(XdgUtils.getXdgCacheHome(), "noctone"))
                    add(File(XdgUtils.getXdgStateHome(), "metrolist") to File(XdgUtils.getXdgStateHome(), "noctone"))
                    add(File(XdgUtils.getXdgConfigHome(), "metrolist") to File(XdgUtils.getXdgConfigHome(), "noctone"))
                    // WebView storage used a capitalized root on Linux.
                    add(File(XdgUtils.getXdgDataHome(), "Metrolist") to File(XdgUtils.getXdgDataHome(), "noctone"))
                    if (OsUtil.isMac) {
                        add(
                            File(userHome, "Library/Application Support/Noctone") to
                                File(userHome, "Library/Application Support/Noctone"),
                        )
                    }
                    if (OsUtil.isWindows) {
                        val localAppData =
                            System.getenv("LOCALAPPDATA")?.takeIf(String::isNotBlank)?.let(::File)
                                ?: File(userHome, "AppData/Local")
                        add(File(localAppData, "Metrolist") to File(localAppData, "Noctone"))
                    }
                }
            roots.forEach { (legacy, current) -> moveTree(legacy, current) }
            // The database file itself was renamed with the brand.
            val dataDir = File(XdgUtils.getXdgDataHome(), "noctone")
            moveFile(File(dataDir, "metrolist.db"), File(dataDir, "noctone.db"))
            moveFile(File(dataDir, "metrolist.db-wal"), File(dataDir, "noctone.db-wal"))
            moveFile(File(dataDir, "metrolist.db-shm"), File(dataDir, "noctone.db-shm"))
        }.onFailure { Logger.w("Migration", "Legacy desktop data migration deferred: ${it.message}") }
    }

    private fun moveTree(legacy: File, current: File) {
        if (!legacy.isDirectory) return
        if (!current.exists()) {
            if (legacy.renameTo(current)) return
        }
        // Target already exists (partial earlier run): merge children, never overwrite.
        current.mkdirs()
        legacy.listFiles().orEmpty().forEach { child ->
            val destination = File(current, child.name)
            if (child.isDirectory) {
                moveTree(child, destination)
            } else {
                moveFile(child, destination)
            }
        }
        if (legacy.listFiles().orEmpty().isEmpty()) legacy.delete()
    }

    private fun moveFile(source: File, destination: File) {
        if (!source.isFile || destination.exists()) return
        destination.parentFile?.mkdirs()
        if (!source.renameTo(destination)) {
            source.copyTo(destination, overwrite = false)
            source.delete()
        }
    }
}
