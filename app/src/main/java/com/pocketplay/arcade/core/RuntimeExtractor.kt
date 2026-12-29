package com.pocketplay.arcade.core

import android.content.Context
import android.system.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Extracts the bundled compatibility runtime archive from assets/runtime_bundle.tar.xz
 * into the app's private internal storage (context.filesDir) on first launch.
 */
class RuntimeExtractor(private val context: Context) {

    companion object {
        private const val ASSET_ARCHIVE = "runtime_bundle.tar.xz"
        private const val RUNTIME_DIR_NAME = "runtime"
        private const val MARKER_FILE_NAME = ".env_ready_v1"
        private const val BUFFER_SIZE = 32 * 1024
    }

    val runtimeDir: File
        get() = File(context.filesDir, RUNTIME_DIR_NAME)

    fun hasBundledRuntime(): Boolean {
        return runCatching {
            context.assets.list("")?.contains(ASSET_ARCHIVE) == true
        }.getOrDefault(false)
    }

    fun isSetupComplete(): Boolean {
        if (!hasBundledRuntime()) return true
        val marker = File(runtimeDir, MARKER_FILE_NAME)
        return marker.exists() && runtimeDir.exists()
    }

    suspend fun extractIfNeeded(onProgress: (percent: Int) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!hasBundledRuntime() || isSetupComplete()) {
                withContext(Dispatchers.Main) { onProgress(100) }
                return@withContext Result.success(Unit)
            }

            runCatching {
                if (runtimeDir.exists()) {
                    runtimeDir.deleteRecursively()
                }
                runtimeDir.mkdirs()

                val totalBytes = estimateAssetSize()
                val rawStream = context.assets.open(ASSET_ARCHIVE)
                val countingStream = ProgressInputStream(rawStream, totalBytes) { pct ->
                    onProgress(pct.coerceIn(0, 98))
                }

                XZCompressorInputStream(BufferedInputStream(countingStream, BUFFER_SIZE)).use { xzIn ->
                    TarArchiveInputStream(xzIn).use { tarIn ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var entry = tarIn.nextEntry
                        val canonicalRoot = runtimeDir.canonicalPath

                        while (entry != null) {
                            val target = File(runtimeDir, entry.name)
                            val targetCanonical = target.canonicalPath
                            if (targetCanonical != canonicalRoot && !targetCanonical.startsWith("$canonicalRoot${File.separator}")) {
                                throw SecurityException("Blocked unsafe archive entry: ${entry.name}")
                            }

                            when {
                                targetCanonical == canonicalRoot -> Unit
                                entry.isDirectory -> {
                                    target.mkdirs()
                                }
                                entry.isSymbolicLink -> {
                                    target.parentFile?.mkdirs()
                                    runCatching {
                                        target.delete()
                                        Os.symlink(entry.linkName, target.absolutePath)
                                    }
                                }
                                entry.isLink -> {
                                    target.parentFile?.mkdirs()
                                    runCatching {
                                        target.delete()
                                        val linkTarget = File(runtimeDir, entry.linkName)
                                        if (linkTarget.exists()) {
                                            Os.link(linkTarget.absolutePath, target.absolutePath)
                                        }
                                    }
                                }
                                entry.isFile -> {
                                    target.parentFile?.mkdirs()
                                    if (target.exists()) target.delete()
                                    FileOutputStream(target).use { out ->
                                        var bytesRead: Int
                                        while (tarIn.read(buffer).also { bytesRead = it } != -1) {
                                            out.write(buffer, 0, bytesRead)
                                        }
                                    }
                                    val mode = entry.mode
                                    if (mode and 0b001_000_000 != 0) {
                                        runCatching { Os.chmod(target.absolutePath, 493) } // 0755
                                    }
                                }
                            }
                            entry = tarIn.nextEntry
                        }
                    }
                }

                prepareDefaultDirectories()
                File(runtimeDir, MARKER_FILE_NAME).writeText("ok")
                withContext(Dispatchers.Main) { onProgress(100) }
            }
        }

    private fun prepareDefaultDirectories() {
        File(runtimeDir, "tmp").mkdirs()
        File(runtimeDir, "home/user/.config").mkdirs()
        File(runtimeDir, "dosdevices").mkdirs()
    }

    private fun estimateAssetSize(): Long {
        return runCatching {
            context.assets.openFd(ASSET_ARCHIVE).use { it.length }
        }.getOrDefault(150L * 1024L * 1024L)
    }

    private class ProgressInputStream(
        private val delegate: InputStream,
        private val totalBytes: Long,
        private val onProgress: (Int) -> Unit
    ) : InputStream() {
        private var readSoFar = 0L
        private var lastPct = -1

        override fun read(): Int {
            val b = delegate.read()
            if (b != -1) update(1)
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val count = delegate.read(b, off, len)
            if (count > 0) update(count.toLong())
            return count
        }

        private fun update(delta: Long) {
            readSoFar += delta
            if (totalBytes > 0) {
                val pct = ((readSoFar * 100L) / totalBytes).toInt()
                if (pct != lastPct) {
                    lastPct = pct
                    onProgress(pct)
                }
            }
        }

        override fun close() = delegate.close()
    }
}
