package com.smartsarisari.pos.ml

import android.content.Context

class SalesAnalyticsEngine(@Suppress("UNUSED_PARAMETER") context: Context) {

    fun bestSellingAnalysis(fallbackData: Map<String, Int>): String {
        return "Top item: ${fallbackData.maxByOrNull { it.value }?.key ?: "No data"}"
    }

    fun salesTrendAnalysis(totalSales: List<Double>): String {
        return "Average sales: ${"%.2f".format(totalSales.average().takeIf { !it.isNaN() } ?: 0.0)}"
    }
}
