package com.smartsarisari.pos.utils

import android.content.Context

enum class ScannerMode { CAMERA, BLUETOOTH }

class SettingsManager(context: Context) {
    companion object {
        private const val PREFS_NAME = "pos_settings"
        private const val KEY_SCANNER_MODE = "scanner_mode"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun scannerMode(): ScannerMode {
        val storedMode = prefs.getString(KEY_SCANNER_MODE, ScannerMode.CAMERA.name).orEmpty()
        return runCatching { ScannerMode.valueOf(storedMode) }
            .getOrDefault(ScannerMode.CAMERA)
    }

    fun setScannerMode(mode: ScannerMode) {
        prefs.edit().putString(KEY_SCANNER_MODE, mode.name).apply()
    }
}
