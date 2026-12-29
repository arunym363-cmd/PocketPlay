package com.pocketplay.arcade.core

import android.content.Context
import java.io.File

/**
 * Orchestrates the internal display bridge, hardware-accelerated 2D/3D graphics
 * backend, and compatibility process for a selected game at 800x600 resolution.
 */
class RuntimeLauncher(private val context: Context) {

    private var virglProcess: Process? = null
    private var gameProcess: Process? = null

    private val runtimeDir: File
        get() = File(context.filesDir, "runtime")

    fun launchGame(exePath: String, workingDir: String, onExit: (Int) -> Unit) {
        stopAll()

        val tmpDir = File(runtimeDir, "tmp").apply { mkdirs() }
        val libDir = File(runtimeDir, "lib")
        val binDir = File(runtimeDir, "bin")

        // 1. Start internal VirGL graphics server for Helio P22 (PowerVR GE8320)
        val virglBin = File(binDir, "virgl_test_server_android")
        if (virglBin.exists()) {
            virglProcess = ProcessBuilder(virglBin.absolutePath, "--use-egl-surfaceless")
                .apply {
                    directory(tmpDir)
                    environment()["TMPDIR"] = tmpDir.absolutePath
                    environment()["LD_LIBRARY_PATH"] = "${context.applicationInfo.nativeLibraryDir}:${libDir.absolutePath}"
                }
                .start()
        }

        // 2. Launch guest executable inside PRoot at fixed 800x600 virtual desktop
        val prootBin = File(binDir, "proot")
        val guestCmd = listOf(
            prootBin.absolutePath,
            "-r", runtimeDir.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sdcard:/mnt/sdcard",
            "-w", "/mnt/sdcard",
            "/usr/local/bin/box86",
            "/usr/local/bin/wine",
            "explorer",
            "/desktop=PocketPlay,800x600",
            exePath
        )

        val pb = ProcessBuilder(guestCmd).apply {
            directory(File(workingDir))
            environment().apply {
                put("HOME", "/home/user")
                put("TMPDIR", "/tmp")
                put("DISPLAY", ":0")
                put("GALLIUM_DRIVER", "virpipe")
                put("MESA_GL_VERSION_OVERRIDE", "3.3")
                put("WINEESYNC", "1")
                put("WINEDLLOVERRIDES", "mscoree,mshtml=")
                put("WINE_D3D_CONFIG", "renderer=gl")
                put("BOX86_DYNAREC_STRONGMEM", "1")
                put("BOX86_NOBANNER", "1")
                put("PROOT_TMP_DIR", tmpDir.absolutePath)
            }
            redirectErrorStream(true)
        }

        Thread({
            runCatching {
                gameProcess = pb.start()
                val exitCode = gameProcess?.waitFor() ?: -1
                onExit(exitCode)
            }.onFailure {
                onExit(-1)
            }
        }, "PocketPlay-Runtime").start()
    }

    fun stopAll() {
        runCatching { gameProcess?.destroyForcibly() }
        runCatching { virglProcess?.destroyForcibly() }
        gameProcess = null
        virglProcess = null
    }
}
