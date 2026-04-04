package com.smartsarisari.pos.ui.credits

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.TransactionEntity
import com.smartsarisari.pos.databinding.ItemCreditRowBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CreditListItemUiModel(
    val transaction: TransactionEntity,
    val isSettling: Boolean
)

class CreditsAdapter(
    private val onMarkPaid: (TransactionEntity) -> Unit,
    private val onOpenDetails: (TransactionEntity) -> Unit
) : ListAdapter<CreditListItemUiModel, CreditsAdapter.CreditViewHolder>(DiffCallback) {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).transaction.transactionId.toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CreditViewHolder {
        val binding = ItemCreditRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CreditViewHolder(binding, dateFormatter, onMarkPaid, onOpenDetails)
    }

    override fun onBindViewHolder(holder: CreditViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CreditViewHolder(
        private val binding: ItemCreditRowBinding,
        private val dateFormatter: SimpleDateFormat,
        private val onMarkPaid: (TransactionEntity) -> Unit,
        private val onOpenDetails: (TransactionEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CreditListItemUiModel) {
            val transaction = item.transaction
            val context = binding.root.context
            val customerName = transaction.customerName?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.walk_in_customer)

            binding.tvCustomerName.text = customerName
            binding.tvCreatedAt.text = context.getString(
                R.string.credit_created_label,
                dateFormatter.format(Date(transaction.createdAt))
            )
            binding.tvAmount.text = context.getString(R.string.inventory_price_format, transaction.totalAmount)
            binding.btnMarkPaid.isEnabled = !item.isSettling
            binding.btnMarkPaid.text = context.getString(
                if (item.isSettling) R.string.settling_action else R.string.mark_as_paid_action
            )
            binding.btnMarkPaid.setOnClickListener { onMarkPaid(transaction) }
            binding.root.setOnClickListener { onOpenDetails(transaction) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<CreditListItemUiModel>() {
        override fun areItemsTheSame(oldItem: CreditListItemUiModel, newItem: CreditListItemUiModel): Boolean =
            oldItem.transaction.transactionId == newItem.transaction.transactionId

        override fun areContentsTheSame(oldItem: CreditListItemUiModel, newItem: CreditListItemUiModel): Boolean =
            oldItem == newItem
    }
}
