package com.pocketplay.arcade.ui

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.pocketplay.arcade.core.RuntimeLauncher
import com.pocketplay.arcade.databinding.ActivityGameBinding
import com.pocketplay.arcade.input.GameSurfaceView
import com.pocketplay.arcade.input.VirtualControlsOverlay

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GAME_TITLE = "game_title"
        const val EXTRA_EXE_PATH = "exe_path"
        const val EXTRA_WORK_DIR = "work_dir"
    }

    private lateinit var binding: ActivityGameBinding
    private lateinit var launcher: RuntimeLauncher
    private var controlsVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        launcher = RuntimeLauncher(this)

        val exePath = intent.getStringExtra(EXTRA_EXE_PATH) ?: run { finish(); return }
        val workDir = intent.getStringExtra(EXTRA_WORK_DIR) ?: filesDir.absolutePath

        setupInputListeners()

        launcher.launchGame(exePath, workDir) {
            runOnUiThread { finish() }
        }
    }

    private fun setupInputListeners() {
        // Default: Direct Touch / Tap-to-Click mapped to 800x600 virtual space
        binding.gameSurface.inputListener = object : GameSurfaceView.InputListener {
            override fun onMouseMove(x: Float, y: Float) {
                // Forward (x, y) to internal display input socket
            }

            override fun onMouseDown(button: Int, x: Float, y: Float) {
                // Forward left/right mouse press to internal display input socket
            }

            override fun onMouseUp(button: Int, x: Float, y: Float) {
                // Forward left/right mouse release to internal display input socket
            }
        }

        // Optional Virtual Joystick & Action Buttons
        binding.virtualControls.keyListener = object : VirtualControlsOverlay.KeyListener {
            override fun onKeyStateChanged(keyCode: Int, pressed: Boolean) {
                // Forward key press/release to internal display input socket
            }
        }

        binding.btnToggleControls.setOnClickListener {
            controlsVisible = !controlsVisible
            binding.virtualControls.visibility = if (controlsVisible) View.VISIBLE else View.GONE
            binding.btnToggleControls.alpha = if (controlsVisible) 1.0f else 0.45f
        }
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }

    override fun onDestroy() {
        launcher.stopAll()
        super.onDestroy()
    }
}
