package com.smartsarisari.pos.ui.inventory

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.zxing.integration.android.IntentIntegrator
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.databinding.ActivityInventoryBinding
import com.smartsarisari.pos.scanner.BluetoothScannerHandler
import com.smartsarisari.pos.utils.ScannerMode
import com.smartsarisari.pos.utils.SettingsManager
import com.smartsarisari.pos.viewmodel.InactiveItemState
import com.smartsarisari.pos.viewmodel.InventoryViewModel
import com.smartsarisari.pos.viewmodel.InventoryVmFactory
import com.smartsarisari.pos.viewmodel.StockInDialogState

class InventoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityInventoryBinding
    private val viewModel: InventoryViewModel by viewModels { InventoryVmFactory(AppContainer.repository(this)) }
    private lateinit var settingsManager: SettingsManager
    private lateinit var inventoryAdapter: InventoryItemAdapter

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        result.contents?.let(viewModel::onBarcodeScanned)
            ?: showMessage(getString(R.string.scanner_unavailable))
    }
    private val bluetoothScannerHandler = BluetoothScannerHandler { viewModel.onBarcodeScanned(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInventoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        settingsManager = SettingsManager(this)
        inventoryAdapter = InventoryItemAdapter { openItemDetails(it.itemId) }

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.listItems.apply {
            layoutManager = LinearLayoutManager(this@InventoryActivity)
            adapter = inventoryAdapter
            setHasFixedSize(true)
        }

        supportFragmentManager.setFragmentResultListener(StockInDialog.REQUEST_KEY, this) { _, bundle ->
            if (bundle.getBoolean(StockInDialog.RESULT_CONFIRMED, false)) {
                viewModel.confirmStockIn(
                    barcode = bundle.getString(StockInDialog.RESULT_BARCODE).orEmpty(),
                    quantity = bundle.getInt(StockInDialog.RESULT_QUANTITY, 1),
                    reactivateOnConfirm = bundle.getBoolean(StockInDialog.RESULT_REACTIVATE, false)
                )
            } else {
                viewModel.clearStockInDialog()
            }
        }

        binding.btnAddItem.setOnClickListener {
            startActivity(Intent(this, AddItemActivity::class.java))
        }
        binding.btnScanBarcode.setOnClickListener { startScan() }
        binding.etSearchQuery.doAfterTextChanged { text ->
            viewModel.search(text?.toString().orEmpty())
        }
        binding.switchScanner.isChecked = settingsManager.scannerMode() == ScannerMode.BLUETOOTH
        binding.switchScanner.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setScannerMode(if (isChecked) ScannerMode.BLUETOOTH else ScannerMode.CAMERA)
        }

        viewModel.items.observe(this) { items ->
            if (binding.etSearchQuery.text?.toString().isNullOrBlank()) {
                updateList(items)
            }
        }
        viewModel.searchResults.observe(this, ::updateList)
        viewModel.message.observe(this, ::showMessage)
        viewModel.stockInDialog.observe(this) { state ->
            state?.let(::showStockInDialog)
        }
        viewModel.inactiveItemPrompt.observe(this) { state ->
            state?.let(::showInactiveItemDialog)
        }
        viewModel.openAddItem.observe(this) { barcode ->
            barcode?.let {
                startActivity(
                    Intent(this, AddItemActivity::class.java)
                        .putExtra(AddItemActivity.EXTRA_PREFILL_BARCODE, it)
                )
                viewModel.clearOpenAddItem()
            }
        }
        viewModel.openItemDetails.observe(this) { itemId ->
            itemId?.let {
                openItemDetails(it)
                viewModel.clearOpenItemDetails()
                viewModel.clearInactivePrompt()
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (
            settingsManager.scannerMode() == ScannerMode.BLUETOOTH &&
            shouldHandleBluetoothScannerInput() &&
            bluetoothScannerHandler.onKeyEvent(event)
        ) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun startScan() {
        if (settingsManager.scannerMode() == ScannerMode.BLUETOOTH) {
            binding.etSearchQuery.clearFocus()
            binding.btnScanBarcode.requestFocus()
            showMessage(getString(R.string.bluetooth_scan_ready_message))
            return
        }

        showMessage(getString(R.string.scan_ready_message))
        val options = ScanOptions()
            .setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES)
            .setPrompt(getString(R.string.inventory_scan_label))
            .setBeepEnabled(true)
            .setOrientationLocked(false)
        scanLauncher.launch(options)
    }

    private fun showStockInDialog(state: StockInDialogState) {
        val existing = supportFragmentManager.findFragmentByTag(StockInDialog.TAG) as? StockInDialog
        if (existing != null) {
            existing.applySuggestedQuantity(state.defaultQuantity, state.currentStock)
            return
        }

        StockInDialog.newInstance(
            itemName = state.itemName,
            barcode = state.barcode,
            currentStock = state.currentStock,
            defaultQuantity = state.defaultQuantity,
            reactivateOnConfirm = state.reactivateOnConfirm
        ).show(supportFragmentManager, StockInDialog.TAG)
    }

    private fun showInactiveItemDialog(state: InactiveItemState) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.inactive_item_title)
            .setMessage(R.string.inactive_item_message)
            .setPositiveButton(R.string.reactivate_add_stock) { _, _ ->
                viewModel.prepareReactivationStockIn(state)
            }
            .setNeutralButton(R.string.open_item_details) { _, _ ->
                viewModel.openExistingItemDetails(state.itemId)
            }
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                viewModel.clearInactivePrompt()
            }
            .setOnCancelListener {
                viewModel.clearInactivePrompt()
            }
            .show()
    }

    private fun updateList(items: List<ItemEntity>) {
        inventoryAdapter.submitList(items)
        binding.tvEmptyState.text = getString(
            if (binding.etSearchQuery.text?.toString().isNullOrBlank()) {
                R.string.inventory_empty_state
            } else {
                R.string.inventory_no_results_state
            }
        )
        binding.tvEmptyState.isVisible = items.isEmpty()
    }

    private fun openItemDetails(itemId: Int) {
        startActivity(
            Intent(this, EditItemActivity::class.java)
                .putExtra(EditItemActivity.EXTRA_ITEM_ID, itemId)
        )
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun shouldHandleBluetoothScannerInput(): Boolean {
        val focusedView = currentFocus ?: return true
        return focusedView !is TextView || !focusedView.onCheckIsTextEditor()
    }
}
