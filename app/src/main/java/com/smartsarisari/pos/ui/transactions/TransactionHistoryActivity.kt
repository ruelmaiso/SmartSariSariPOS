package com.smartsarisari.pos.ui.transactions

import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.databinding.ActivityTransactionsBinding
import com.smartsarisari.pos.viewmodel.TransactionsViewModel
import com.smartsarisari.pos.viewmodel.TransactionsVmFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTransactionsBinding
    private val viewModel: TransactionsViewModel by viewModels { TransactionsVmFactory(AppContainer.repository(this)) }
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private var filteredTransactions: List<TransactionEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.etSearchTransaction.doAfterTextChanged {
            viewModel.setSearchQuery(it?.toString().orEmpty())
        }

        viewModel.transactions.observe(this) { list ->
            filteredTransactions = list
            renderTransactions(list)
        }
    }

    private fun renderTransactions(transactions: List<TransactionEntity>) {
        val labels = transactions.map { transaction ->
            val customerName = transaction.customerName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.walk_in_customer)
            val paidAt = transaction.paidAt ?: transaction.createdAt
            buildString {
                append("#")
                append(transaction.transactionId)
                append("  ")
                append(customerName)
                append('\n')
                append(dateFormatter.format(Date(paidAt)))
                append("  ")
                append(getString(R.string.inventory_price_format, transaction.totalAmount))
            }
        }

        binding.listTransactions.adapter = ArrayAdapter(
            this,
            R.layout.item_transaction_row,
            R.id.tvTransactionLabel,
            labels
        )
        binding.tvEmptyState.isVisible = transactions.isEmpty()
        binding.listTransactions.setOnItemClickListener { _, _, position, _ ->
            if (position !in filteredTransactions.indices) return@setOnItemClickListener
            val transaction = filteredTransactions[position]
            val customerName = transaction.customerName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.walk_in_customer)
            val paidAt = transaction.paidAt?.let { dateFormatter.format(Date(it)) }
                ?: getString(R.string.not_paid_yet)
            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.transaction_dialog_title, transaction.transactionId))
                .setMessage(
                    buildString {
                        append(getString(R.string.customer_label, customerName))
                        append('\n')
                        append(getString(R.string.created_at_label, dateFormatter.format(Date(transaction.createdAt))))
                        append('\n')
                        append(getString(R.string.paid_at_label, paidAt))
                        append('\n')
                        append(getString(R.string.transaction_total_label, transaction.totalAmount))
                        append('\n')
                        append(getString(R.string.payment_label, transaction.paymentType))
                    }
                )
                .setPositiveButton(R.string.close, null)
                .show()
        }
    }
}
