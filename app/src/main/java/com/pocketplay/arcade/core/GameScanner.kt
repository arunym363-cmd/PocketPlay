package com.pocketplay.arcade.core

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class GameEntry(
    val title: String,
    val exePath: String,
    val folderPath: String,
    val sizeBytes: Long
)

/**
 * Recursively scans /sdcard/Download for Windows .exe game executables.
 * Filters out common installers and redistributables.
 */
object GameScanner {

    private const val MAX_DEPTH = 3

    private val IGNORED_PREFIXES = listOf(
        "unins", "setup", "install", "vc_redist", "vcredist",
        "dxsetup", "dotnet", "crashreport", "updater", "config"
    )

    suspend fun scanDownloadFolder(): List<GameEntry> = withContext(Dispatchers.IO) {
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadDir.exists() || !downloadDir.isDirectory) {
            return@withContext emptyList()
        }

        val results = mutableListOf<GameEntry>()
        scanRecursive(downloadDir, 0, results)
        results.sortedBy { it.title.lowercase() }
    }

    private fun scanRecursive(dir: File, depth: Int, out: MutableList<GameEntry>) {
        if (depth > MAX_DEPTH) return
        val children = dir.listFiles() ?: return

        for (file in children) {
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) {
                scanRecursive(file, depth + 1, out)
            } else if (file.isFile && file.name.endsWith(".exe", ignoreCase = true)) {
                val lower = file.nameWithoutExtension.lowercase()
                if (IGNORED_PREFIXES.any { lower.startsWith(it) }) continue

                val displayTitle = cleanTitle(file)
                out.add(
                    GameEntry(
                        title = displayTitle,
                        exePath = file.absolutePath,
                        folderPath = file.parentFile?.absolutePath ?: dir.absolutePath,
                        sizeBytes = file.length()
                    )
                )
            }
        }
    }

    private fun cleanTitle(exeFile: File): String {
        val base = exeFile.nameWithoutExtension
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        val parentName = exeFile.parentFile?.name ?: ""
        return if (base.equals("game", ignoreCase = true) || base.equals("launcher", ignoreCase = true)) {
            if (parentName.isNotBlank() && !parentName.equals("Download", ignoreCase = true)) {
                parentName.replace('_', ' ').trim()
            } else {
                base
            }
        } else {
            base
        }
    }
}
