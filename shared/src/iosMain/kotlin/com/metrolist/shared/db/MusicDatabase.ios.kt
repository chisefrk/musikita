package com.metrolist.shared.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal fun iosDatabaseFilePath(): String {
    val paths = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
    val base = requireNotNull(paths.firstOrNull() as? String)
    val noctoneDir = "$base/noctone"
    val fileManager = NSFileManager.defaultManager
    check(
        fileManager.fileExistsAtPath(noctoneDir) ||
            fileManager.createDirectoryAtPath(noctoneDir, withIntermediateDirectories = true, attributes = null, error = null),
    )
    // One-time move of the pre-rename database so existing installs keep their library.
    val legacyDb = "$base/metrolist/metrolist.db"
    val currentDb = "$noctoneDir/noctone.db"
    if (!fileManager.fileExistsAtPath(currentDb) && fileManager.fileExistsAtPath(legacyDb)) {
        listOf("", "-wal", "-shm").forEach { suffix ->
            val source = legacyDb + suffix
            if (fileManager.fileExistsAtPath(source)) {
                fileManager.moveItemAtPath(source, currentDb + suffix, error = null)
            }
        }
    }
    return currentDb
}

@OptIn(ExperimentalForeignApi::class)
actual fun getDatabaseBuilder(context: Any?): RoomDatabase.Builder<MusicDatabase> =
    getIosDatabaseBuilder(context as? String ?: iosDatabaseFilePath())

internal fun getIosDatabaseBuilder(path: String): RoomDatabase.Builder<MusicDatabase> {
    if (NSFileManager.defaultManager.fileExistsAtPath(path)) {
        val version =
            runCatching {
                BundledSQLiteDriver().open(path, SQLITE_OPEN_READONLY).use { connection ->
                    connection.prepare("PRAGMA user_version").use { statement ->
                        if (statement.step()) statement.getLong(0).toInt() else null
                    }
                }
            }.getOrNull()
        version?.let(::checkDatabaseVersion)
    }
    return Room
        .databaseBuilder<MusicDatabase>(name = path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addCallback(LegacyUserLyricsRecovery)
        .addCallback(SongPlayTimeRecovery)
        .addMigrations(*DATABASE_MIGRATIONS)
}
