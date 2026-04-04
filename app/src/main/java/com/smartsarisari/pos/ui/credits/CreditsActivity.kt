package com.smartsarisari.pos.ui.credits

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.databinding.ActivityCreditsBinding
import com.smartsarisari.pos.viewmodel.CreditsViewModel
import com.smartsarisari.pos.viewmodel.CreditsVmFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CreditsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreditsBinding
    private val viewModel: CreditsViewModel by viewModels { CreditsVmFactory(AppContainer.repository(this)) }
    private val adapter = CreditsAdapter(::confirmSettlement, ::showCreditDetails)
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private var credits: List<TransactionEntity> = emptyList()
    private var settlingTransactionId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreditsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.listCredits.layoutManager = LinearLayoutManager(this)
        binding.listCredits.adapter = adapter
        binding.etSearchCredit.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }

        viewModel.credits.observe(this) { transactions ->
            credits = transactions
            renderCredits()
        }
        viewModel.settlingTransactionId.observe(this) { transactionId ->
            settlingTransactionId = transactionId
            renderCredits()
        }
        viewModel.message.observe(this, ::showMessage)
    }

    private fun renderCredits() {
        adapter.submitList(
            credits.map { transaction ->
                CreditListItemUiModel(
                    transaction = transaction,
                    isSettling = transaction.transactionId == settlingTransactionId
                )
            }
        )
        binding.tvEmptyState.isVisible = credits.isEmpty()
    }

    private fun confirmSettlement(transaction: TransactionEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.settle_credit_title))
            .setMessage(
                getString(
                    R.string.settle_credit_message,
                    transaction.customerName?.takeIf { it.isNotBlank() } ?: getString(R.string.walk_in_customer),
                    transaction.totalAmount
                )
            )
            .setPositiveButton(R.string.mark_as_paid_action) { _, _ ->
                viewModel.settleCredit(transaction.transactionId)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showCreditDetails(transaction: TransactionEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.transaction_dialog_title, transaction.transactionId))
            .setMessage(
                buildString {
                    append(
                        getString(
                            R.string.customer_label,
                            transaction.customerName?.takeIf { it.isNotBlank() } ?: getString(R.string.walk_in_customer)
                        )
                    )
                    append('\n')
                    append(getString(R.string.created_at_label, dateFormatter.format(Date(transaction.createdAt))))
                    append('\n')
                    append(getString(R.string.transaction_total_label, transaction.totalAmount))
                    append('\n')
                    append(getString(R.string.payment_label, transaction.paymentType))
                }
            )
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }
}
