package com.pocketplay.arcade.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.pocketplay.arcade.core.GameEntry
import com.pocketplay.arcade.core.GameScanner
import com.pocketplay.arcade.core.RuntimeExtractor
import com.pocketplay.arcade.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var extractor: RuntimeExtractor
    private val adapter = GameAdapter { game -> launchGame(game) }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scanGames()
        } else {
            showEmptyState(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        extractor = RuntimeExtractor(this)
        binding.gamesRecycler.layoutManager = GridLayoutManager(this, 2)
        binding.gamesRecycler.adapter = adapter

        binding.btnRefresh.setOnClickListener { checkPermissionAndScan() }

        startSilentSetup()
    }

    private fun startSilentSetup() {
        if (!extractor.hasBundledRuntime() || extractor.isSetupComplete()) {
            showLibraryUi()
            checkPermissionAndScan()
            return
        }

        binding.setupContainer.visibility = View.VISIBLE
        binding.libraryContainer.visibility = View.GONE

        lifecycleScope.launch {
            val result = extractor.extractIfNeeded { pct ->
                runOnUiThread {
                    binding.setupProgress.progress = pct
                    binding.setupPercent.text = "$pct%"
                }
            }
            if (result.isSuccess) {
                showLibraryUi()
                checkPermissionAndScan()
            } else {
                val err = result.exceptionOrNull()
                val detail = err?.let { "\n(${it.javaClass.simpleName}: ${it.message})" } ?: ""
                binding.setupStatus.text = getString(com.pocketplay.arcade.R.string.setup_failed) + detail
            }
        }
    }

    private fun showLibraryUi() {
        binding.setupContainer.visibility = View.GONE
        binding.libraryContainer.visibility = View.VISIBLE
    }

    private fun checkPermissionAndScan() {
        val perm = Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            scanGames()
        } else {
            storagePermissionLauncher.launch(perm)
        }
    }

    private fun scanGames() {
        lifecycleScope.launch {
            val games = GameScanner.scanDownloadFolder()
            adapter.submitList(games)
            showEmptyState(games.isEmpty())
        }
    }

    private fun showEmptyState(empty: Boolean) {
        binding.emptyView.visibility = if (empty) View.VISIBLE else View.GONE
        binding.gamesRecycler.visibility = if (empty) View.GONE else View.VISIBLE
    }

    private fun launchGame(game: GameEntry) {
        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra(GameActivity.EXTRA_GAME_TITLE, game.title)
            putExtra(GameActivity.EXTRA_EXE_PATH, game.exePath)
            putExtra(GameActivity.EXTRA_WORK_DIR, game.folderPath)
        }
        startActivity(intent)
    }
}
