package com.smartsarisari.pos.ui.reports

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.snackbar.Snackbar
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.databinding.ActivityReportsBinding
import com.smartsarisari.pos.viewmodel.DashboardViewModel
import com.smartsarisari.pos.viewmodel.DashboardVmFactory

class ReportsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReportsBinding
    private val viewModel: DashboardViewModel by viewModels {
        DashboardVmFactory(AppContainer.repository(this))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        viewModel.dailyIncome.observe(this) {
            updateChart()
            updateIncomeBreakdown()
        }
        viewModel.weeklyIncome.observe(this) {
            updateChart()
            updateIncomeBreakdown()
        }
        viewModel.monthlyIncome.observe(this) {
            updateChart()
            updateIncomeBreakdown()
        }
        viewModel.yearlyIncome.observe(this) {
            updateChart()
            updateIncomeBreakdown()
        }
        viewModel.bestSellingItems.observe(this) { items ->
            binding.tvTopProducts.text = if (items.isEmpty()) {
                getString(R.string.no_best_selling_items)
            } else {
                items.joinToString("\n") { item ->
                    getString(R.string.best_selling_item_format, item.itemName, item.totalQuantity)
                }
            }
        }
        viewModel.outOfStockItems.observe(this) { items ->
            binding.tvLowStock.text = if (items.isEmpty()) {
                getString(R.string.no_out_of_stock_items)
            } else {
                items.joinToString("\n") { item -> item.name }
            }
        }
        viewModel.message.observe(this) { message ->
            if (message.isNullOrBlank()) return@observe
            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        }
        viewModel.load()
    }

    private fun updateIncomeBreakdown() {
        binding.tvIncomeBreakdown.text = getString(
            R.string.reports_income_breakdown,
            viewModel.dailyIncome.value ?: 0.0,
            viewModel.weeklyIncome.value ?: 0.0,
            viewModel.monthlyIncome.value ?: 0.0,
            viewModel.yearlyIncome.value ?: 0.0
        )
    }

    private fun updateChart() {
        val entries = listOf(
            BarEntry(0f, viewModel.dailyIncome.value?.toFloat() ?: 0f),
            BarEntry(1f, viewModel.weeklyIncome.value?.toFloat() ?: 0f),
            BarEntry(2f, viewModel.monthlyIncome.value?.toFloat() ?: 0f),
            BarEntry(3f, viewModel.yearlyIncome.value?.toFloat() ?: 0f)
        )
        val dataSet = BarDataSet(entries, getString(R.string.dashboard_income_chart_label))
        binding.salesChart.data = BarData(dataSet)
        binding.salesChart.description.isEnabled = false
        binding.salesChart.axisRight.isEnabled = false
        binding.salesChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        binding.salesChart.xAxis.granularity = 1f
        binding.salesChart.xAxis.valueFormatter = IndexAxisValueFormatter(
            listOf(
                getString(R.string.daily_label),
                getString(R.string.weekly_label),
                getString(R.string.monthly_label),
                getString(R.string.yearly_label)
            )
        )
        binding.salesChart.invalidate()
    }
}
