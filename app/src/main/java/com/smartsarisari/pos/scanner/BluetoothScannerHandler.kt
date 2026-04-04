package com.smartsarisari.pos.scanner

import android.view.KeyEvent

class BluetoothScannerHandler(private val onBarcodeCaptured: (String) -> Unit) {
    private val buffer = StringBuilder()

    fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        if (
            event.keyCode == KeyEvent.KEYCODE_ENTER ||
            event.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            event.keyCode == KeyEvent.KEYCODE_TAB
        ) {
            val barcode = buffer.toString().trim()
            if (barcode.isNotEmpty()) onBarcodeCaptured(barcode)
            buffer.clear()
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_DEL) {
            if (buffer.isNotEmpty()) {
                buffer.deleteCharAt(buffer.lastIndex)
            }
            return true
        }

        val unicodeChar = event.unicodeChar
        if (unicodeChar <= 0) return false

        val char = unicodeChar.toChar()
        if (!Character.isISOControl(char) && !char.isWhitespace()) {
            buffer.append(char)
        }
        return true
    }
}
