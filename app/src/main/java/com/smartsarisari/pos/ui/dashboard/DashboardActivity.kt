package com.smartsarisari.pos.ui.dashboard

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.AnalyticsTimeRanges
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.database.PaymentType
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.databinding.ActivityDashboardBinding
import com.smartsarisari.pos.ui.credits.CreditsActivity
import com.smartsarisari.pos.ui.inventory.InventoryActivity
import com.smartsarisari.pos.ui.pos.PosActivity
import com.smartsarisari.pos.ui.reports.ReportsActivity
import com.smartsarisari.pos.ui.settings.SettingsActivity
import com.smartsarisari.pos.ui.transactions.TransactionHistoryActivity
import com.smartsarisari.pos.viewmodel.DashboardViewModel
import com.smartsarisari.pos.viewmodel.DashboardVmFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardActivity : AppCompatActivity() {
    private companion object {
        const val MAX_VISIBLE_STOCK_ALERT_ITEMS = 3
    }

    private lateinit var binding: ActivityDashboardBinding
    private val repository by lazy(LazyThreadSafetyMode.NONE) { AppContainer.repository(this) }
    private val viewModel: DashboardViewModel by viewModels { DashboardVmFactory(repository) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }
        binding.btnNewTransaction.setOnClickListener {
            startActivity(Intent(this, PosActivity::class.java))
        }
        binding.navigationView.setCheckedItem(R.id.nav_dashboard)
        binding.navigationView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.nav_dashboard -> true
                R.id.nav_inventory -> {
                    startActivity(Intent(this, InventoryActivity::class.java))
                    true
                }
                R.id.nav_transactions -> {
                    startActivity(Intent(this, TransactionHistoryActivity::class.java))
                    true
                }
                R.id.nav_credits -> {
                    startActivity(Intent(this, CreditsActivity::class.java))
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportsActivity::class.java))
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }

        viewModel.dailyIncome.observe(this) { amount ->
            binding.tvSummaryTodayIncome.text = getString(R.string.inventory_price_format, amount)
        }
        viewModel.lowStockItems.observe(this) { items ->
            binding.tvSummaryLowStock.text = formatStockAlertItems(items)
        }
        viewModel.message.observe(this) { message ->
            if (message.isNullOrBlank()) return@observe
            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
        loadTodaySummary()
    }

    private fun loadTodaySummary() {
        lifecycleScope.launch {
            val summary = withContext(Dispatchers.IO) {
                val todayWindow = AnalyticsTimeRanges.day()
                val allItemsById = repository.getAllItems().associateBy { it.itemId }
                val topItemQuantities = linkedMapOf<Int, Long>()
                val todaysTransactions = repository.getAllTransactions().filter { transaction ->
                    transactionEffectiveTime(transaction)?.let { timestamp ->
                        timestamp in todayWindow.startAt..todayWindow.endAt
                    } == true
                }

                todaysTransactions.forEach { transaction ->
                    repository.getTransactionItems(transaction.transactionId).forEach { line ->
                        topItemQuantities[line.itemId] = (topItemQuantities[line.itemId] ?: 0L) + line.quantity
                    }
                }

                val topItem = topItemQuantities.maxByOrNull { it.value }?.let { entry ->
                    val itemName = allItemsById[entry.key]?.name ?: getString(R.string.unknown_item)
                    getString(R.string.top_item_today_format, itemName, entry.value)
                } ?: getString(R.string.dashboard_no_top_item)

                DashboardTodaySummary(
                    transactionCount = todaysTransactions.size,
                    topItemLabel = topItem
                )
            }

            binding.tvSummaryTodayTransactions.text = resources.getQuantityString(
                R.plurals.dashboard_transaction_count,
                summary.transactionCount,
                summary.transactionCount
            )
            binding.tvSummaryTopItem.text = summary.topItemLabel
        }
    }

    private fun transactionEffectiveTime(transaction: TransactionEntity): Long? =
        if (transaction.paymentType == PaymentType.CREDIT) transaction.paidAt else transaction.createdAt

    private fun formatStockAlertItems(items: List<ItemEntity>): String {
        val uniqueItems = items.distinctBy { it.itemId }
        if (uniqueItems.isEmpty()) return getString(R.string.dashboard_no_stock_alerts)

        val visibleNames = uniqueItems
            .take(MAX_VISIBLE_STOCK_ALERT_ITEMS)
            .map { item ->
                getString(R.string.dashboard_stock_alert_item_format, item.name, item.stock)
            }
            .toMutableList()

        val remainingCount = uniqueItems.size - visibleNames.size
        if (remainingCount > 0) {
            visibleNames += resources.getQuantityString(
                R.plurals.dashboard_more_stock_alert_items,
                remainingCount,
                remainingCount
            )
        }
        return visibleNames.joinToString(separator = "\n")
    }

    private data class DashboardTodaySummary(
        val transactionCount: Int,
        val topItemLabel: String
    )
}
