package com.smartsarisari.pos.ui.pos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.databinding.ItemPosSearchResultBinding

class PosSearchResultsAdapter(
    private val onAddClick: (ItemEntity) -> Unit
) : ListAdapter<ItemEntity, PosSearchResultsAdapter.SearchResultViewHolder>(DiffCallback) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).itemId.toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SearchResultViewHolder {
        val binding = ItemPosSearchResultBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SearchResultViewHolder(binding, onAddClick)
    }

    override fun onBindViewHolder(holder: SearchResultViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SearchResultViewHolder(
        private val binding: ItemPosSearchResultBinding,
        private val onAddClick: (ItemEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ItemEntity) {
            val context = binding.root.context
            binding.tvName.text = item.name
            binding.tvBarcode.text = context.getString(R.string.inventory_barcode_format, item.barcode)
            binding.tvStock.text = context.getString(R.string.inventory_stock_format, item.stock)
            binding.tvPrice.text = context.getString(R.string.inventory_price_format, item.price)
            binding.btnAdd.setOnClickListener { onAddClick(item) }
            binding.root.setOnClickListener { onAddClick(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ItemEntity>() {
        override fun areItemsTheSame(oldItem: ItemEntity, newItem: ItemEntity): Boolean =
            oldItem.itemId == newItem.itemId

        override fun areContentsTheSame(oldItem: ItemEntity, newItem: ItemEntity): Boolean =
            oldItem == newItem
    }
}
