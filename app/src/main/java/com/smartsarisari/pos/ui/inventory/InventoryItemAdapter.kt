package com.smartsarisari.pos.ui.inventory

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.databinding.ItemInventoryRowBinding

class InventoryItemAdapter(
    private val onItemClick: (ItemEntity) -> Unit
) : ListAdapter<ItemEntity, InventoryItemAdapter.InventoryItemViewHolder>(DiffCallback) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).itemId.toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryItemViewHolder {
        val binding = ItemInventoryRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return InventoryItemViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: InventoryItemViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class InventoryItemViewHolder(
        private val binding: ItemInventoryRowBinding,
        private val onItemClick: (ItemEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ItemEntity) {
            val context = binding.root.context
            val isActive = item.status.equals("ACTIVE", ignoreCase = true)
            val statusText = if (isActive) R.string.status_active else R.string.status_inactive
            val statusBackground = if (isActive) R.color.status_active_bg else R.color.status_inactive_bg
            val statusColor = if (isActive) R.color.status_active_text else R.color.status_inactive_text
            val stockBackground = if (item.stock > 0) R.color.stock_highlight_bg else R.color.danger_bg
            val stockColor = if (item.stock > 0) R.color.stock_highlight_text else R.color.danger_text

            binding.tvName.text = item.name
            binding.tvBarcode.text = context.getString(R.string.inventory_barcode_format, item.barcode)
            binding.tvStock.text = context.getString(R.string.inventory_stock_format, item.stock)
            binding.tvPrice.text = context.getString(R.string.inventory_price_format, item.price)
            binding.tvCategory.text = context.getString(R.string.inventory_category_format, item.category)
            binding.chipStatus.text = context.getString(statusText)
            binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(context, statusBackground))
            binding.chipStatus.setTextColor(ContextCompat.getColor(context, statusColor))
            binding.cardStock.setCardBackgroundColor(ContextCompat.getColor(context, stockBackground))
            binding.tvStock.setTextColor(ContextCompat.getColor(context, stockColor))
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ItemEntity>() {
        override fun areItemsTheSame(oldItem: ItemEntity, newItem: ItemEntity): Boolean =
            oldItem.itemId == newItem.itemId

        override fun areContentsTheSame(oldItem: ItemEntity, newItem: ItemEntity): Boolean =
            oldItem == newItem
    }
}
