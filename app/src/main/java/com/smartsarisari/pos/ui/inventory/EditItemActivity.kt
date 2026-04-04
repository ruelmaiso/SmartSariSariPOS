package com.smartsarisari.pos.ui.inventory

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.databinding.ActivityEditItemBinding
import com.smartsarisari.pos.viewmodel.ItemEditViewModel
import com.smartsarisari.pos.viewmodel.ItemEditVmFactory

class EditItemActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditItemBinding
    private val viewModel: ItemEditViewModel by viewModels { ItemEditVmFactory(AppContainer.repository(this)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val itemId = intent.getIntExtra(EXTRA_ITEM_ID, -1)
        if (itemId == -1) {
            showMessage(getString(R.string.item_not_found))
            finish()
            return
        }

        viewModel.loadItem(itemId)

        binding.btnSaveItem.setOnClickListener {
            val name = binding.etItemName.text.toString()
            val price = binding.etPrice.text.toString().toDoubleOrNull()
            val stock = binding.etStock.text.toString().toIntOrNull() ?: 0
            val category = binding.etCategory.text.toString().ifBlank { "General" }
            if (name.isBlank() || price == null) {
                showMessage(getString(R.string.field_required_name_price))
                return@setOnClickListener
            }
            viewModel.updateCurrentItem(name, price, stock, category)
        }

        binding.btnDeleteItem.setOnClickListener {
            viewModel.softDeleteCurrentItem()
        }

        viewModel.item.observe(this) { item ->
            if (item == null) {
                showMessage(getString(R.string.item_not_found))
                finish()
                return@observe
            }
            binding.etItemName.setText(item.name)
            binding.etPrice.setText(item.price.toString())
            binding.etStock.setText(item.stock.toString())
            binding.etCategory.setText(item.category)
            binding.etBarcode.setText(item.barcode)
            bindStatusChip(item.status)
        }

        viewModel.message.observe(this) {
            showMessage(it)
            if (it.contains("inactive", true)) finish()
        }
    }

    private fun bindStatusChip(status: String) {
        val isActive = status.equals("ACTIVE", ignoreCase = true)
        val statusText = if (isActive) R.string.status_active else R.string.status_inactive
        val backgroundColor = if (isActive) R.color.status_active_bg else R.color.status_inactive_bg
        val textColor = if (isActive) R.color.status_active_text else R.color.status_inactive_text

        binding.tvStatus.text = getString(statusText)
        binding.tvStatus.chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this, backgroundColor))
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, textColor))
        binding.btnDeleteItem.isEnabled = isActive
        binding.btnDeleteItem.text = getString(if (isActive) R.string.deactivate_item else R.string.item_already_inactive)
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_ITEM_ID = "extra_item_id"
    }
}
