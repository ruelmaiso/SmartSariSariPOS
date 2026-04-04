package com.smartsarisari.pos.ui.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.smartsarisari.pos.R
import com.smartsarisari.pos.databinding.ActivitySettingsBinding
import com.smartsarisari.pos.utils.ScannerMode
import com.smartsarisari.pos.utils.SettingsManager

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settingsManager: SettingsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        settingsManager = SettingsManager(this)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.switchScanner.isChecked = settingsManager.scannerMode() == ScannerMode.BLUETOOTH
        binding.switchScanner.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setScannerMode(if (isChecked) ScannerMode.BLUETOOTH else ScannerMode.CAMERA)
            Snackbar.make(
                binding.root,
                getString(if (isChecked) R.string.settings_bluetooth_enabled else R.string.settings_camera_enabled),
                Snackbar.LENGTH_SHORT
            ).show()
        }
    }
}
