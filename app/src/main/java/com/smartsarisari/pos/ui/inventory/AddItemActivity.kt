package com.smartsarisari.pos.ui.inventory

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.databinding.ActivityAddItemBinding
import com.smartsarisari.pos.viewmodel.ItemEditViewModel
import com.smartsarisari.pos.viewmodel.ItemEditVmFactory

class AddItemActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddItemBinding
    private val viewModel: ItemEditViewModel by viewModels { ItemEditVmFactory(AppContainer.repository(this)) }

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        result.contents?.let { binding.etBarcode.setText(it.trim()) }
            ?: showMessage(getString(R.string.scanner_unavailable))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        intent.getStringExtra(EXTRA_PREFILL_BARCODE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { binding.etBarcode.setText(it) }

        binding.btnScanBarcode.setOnClickListener { startScan() }
        binding.btnSaveItem.setOnClickListener {
            val name = binding.etItemName.text.toString()
            val price = binding.etPrice.text.toString().toDoubleOrNull()
            val stock = binding.etStock.text.toString().toIntOrNull() ?: 0
            val category = binding.etCategory.text.toString().ifBlank { "General" }
            val barcode = binding.etBarcode.text.toString().trim().ifBlank { null }
            if (name.isBlank() || price == null) {
                showMessage(getString(R.string.field_required_name_price))
                return@setOnClickListener
            }
            viewModel.saveNewItem(name, price, stock, category, barcode)
        }

        viewModel.message.observe(this) {
            showMessage(it)
            if (it.contains("added", true)) finish()
            if (it.contains("saved", true)) finish()
        }
    }

    private fun startScan() {
        showMessage(getString(R.string.scan_ready_message))
        val options = ScanOptions()
            .setDesiredBarcodeFormats(com.google.zxing.integration.android.IntentIntegrator.ALL_CODE_TYPES)
            .setPrompt(getString(R.string.inventory_scan_label))
            .setBeepEnabled(true)
            .setOrientationLocked(false)
        scanLauncher.launch(options)
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_PREFILL_BARCODE = "extra_prefill_barcode"
    }
}
