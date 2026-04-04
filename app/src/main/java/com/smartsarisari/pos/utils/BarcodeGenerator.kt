package com.smartsarisari.pos.utils

object BarcodeGenerator {
    fun generate(sequence: Int): String = "SSS" + sequence.toString().padStart(6, '0')
}