package com.smartsarisari.pos.ui.pos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.databinding.ItemPosCartBinding

data class CartLineUiModel(
    val item: ItemEntity,
    val quantity: Int
)

class PosCartAdapter(
    private val onIncrease: (ItemEntity) -> Unit,
    private val onDecrease: (ItemEntity) -> Unit
) : ListAdapter<CartLineUiModel, PosCartAdapter.CartLineViewHolder>(DiffCallback) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).item.itemId.toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartLineViewHolder {
        val binding = ItemPosCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartLineViewHolder(binding, onIncrease, onDecrease)
    }

    override fun onBindViewHolder(holder: CartLineViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CartLineViewHolder(
        private val binding: ItemPosCartBinding,
        private val onIncrease: (ItemEntity) -> Unit,
        private val onDecrease: (ItemEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(line: CartLineUiModel) {
            val context = binding.root.context
            val lineTotal = line.item.price * line.quantity

            binding.tvName.text = line.item.name
            binding.tvUnitPrice.text = context.getString(R.string.cart_line_price_format, line.item.price)
            binding.tvLineTotal.text = context.getString(R.string.cart_line_total_format, lineTotal)
            binding.tvQuantity.text = context.getString(R.string.cart_quantity_format, line.quantity)
            binding.btnIncreaseQty.setOnClickListener { onIncrease(line.item) }
            binding.btnDecreaseQty.setOnClickListener { onDecrease(line.item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<CartLineUiModel>() {
        override fun areItemsTheSame(oldItem: CartLineUiModel, newItem: CartLineUiModel): Boolean =
            oldItem.item.itemId == newItem.item.itemId

        override fun areContentsTheSame(oldItem: CartLineUiModel, newItem: CartLineUiModel): Boolean =
            oldItem == newItem
    }
}
