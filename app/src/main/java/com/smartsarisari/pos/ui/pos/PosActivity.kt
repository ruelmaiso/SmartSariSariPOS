package com.smartsarisari.pos.ui.pos

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.TextView
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.zxing.integration.android.IntentIntegrator
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.smartsarisari.pos.AppContainer
import com.smartsarisari.pos.R
import com.smartsarisari.pos.database.ItemEntity
import com.smartsarisari.pos.databinding.ActivityPosBinding
import com.smartsarisari.pos.printer.BluetoothPrinterManager
import com.smartsarisari.pos.printer.PairedPrinter
import com.smartsarisari.pos.scanner.BluetoothScannerHandler
import com.smartsarisari.pos.utils.ScannerMode
import com.smartsarisari.pos.utils.SettingsManager
import com.smartsarisari.pos.viewmodel.CheckoutMode
import com.smartsarisari.pos.viewmodel.PosViewModel
import com.smartsarisari.pos.viewmodel.PosVmFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PosActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPosBinding
    private val viewModel: PosViewModel by viewModels { PosVmFactory(AppContainer.repository(this)) }
    private lateinit var settingsManager: SettingsManager
    private val printerManager = BluetoothPrinterManager()
    private lateinit var searchResultsAdapter: PosSearchResultsAdapter
    private lateinit var cartAdapter: PosCartAdapter
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)

    private var pendingScannedItemCount: Int? = null
    private var pendingReceiptToPrint: String? = null

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        result.contents?.let(::handleScannedBarcode)
            ?: showMessage(getString(R.string.scanner_unavailable))
    }
    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val receiptText = pendingReceiptToPrint
            pendingReceiptToPrint = null

            if (!granted) {
                showMessage(getString(R.string.printer_permission_required))
                return@registerForActivityResult
            }

            receiptText?.let(::showPrinterPicker)
        }
    private val bluetoothScannerHandler = BluetoothScannerHandler(::handleScannedBarcode)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPosBinding.inflate(layoutInflater)
        setContentView(binding.root)
        settingsManager = SettingsManager(this)
        searchResultsAdapter = PosSearchResultsAdapter(::addSearchResultToCart)
        cartAdapter = PosCartAdapter(
            onIncrease = {
                val previousCount = currentCartItemCount()
                viewModel.updateQty(it, 1)
                if (currentCartItemCount() > previousCount) {
                    flashCartHighlight()
                }
            },
            onDecrease = { viewModel.updateQty(it, -1) }
        )

        binding.topAppBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.listSearchResults.apply {
            layoutManager = LinearLayoutManager(this@PosActivity)
            adapter = searchResultsAdapter
            setHasFixedSize(true)
        }
        binding.listCart.apply {
            layoutManager = LinearLayoutManager(this@PosActivity)
            adapter = cartAdapter
            setHasFixedSize(true)
        }

        binding.btnScanBarcode.setOnClickListener { startScan() }
        binding.btnPay.setOnClickListener {
            viewModel.setPaymentMode(CheckoutMode.PAID)
            viewModel.checkoutSelectedMode()
        }
        binding.btnCredit.setOnClickListener {
            viewModel.setPaymentMode(CheckoutMode.CREDIT)
            viewModel.checkoutSelectedMode()
        }
        binding.etSearchName.doAfterTextChanged { text ->
            viewModel.searchByName(text?.toString().orEmpty())
        }
        binding.etCustomerName.doAfterTextChanged { text ->
            viewModel.setCustomerName(text?.toString().orEmpty())
        }
        binding.btnScanBarcode.post { binding.btnScanBarcode.requestFocus() }

        viewModel.cart.observe(this) { map ->
            val lines = map.entries.map { CartLineUiModel(item = it.key, quantity = it.value) }
            cartAdapter.submitList(lines)
            val itemCount = map.values.sum()
            binding.tvItemCount.text = getString(R.string.pos_item_count, itemCount)
            binding.tvCartEmptyState.isVisible = lines.isEmpty()

            val previousCount = pendingScannedItemCount
            if (previousCount != null && itemCount > previousCount) {
                playScanSuccessFeedback()
                flashCartHighlight()
                pendingScannedItemCount = null
            }
        }
        viewModel.total.observe(this) {
            binding.tvTotal.text = getString(R.string.inventory_price_format, it)
        }
        viewModel.message.observe(this) { message ->
            if (pendingScannedItemCount != null && message.isNotBlank()) {
                pendingScannedItemCount = null
            }
            showMessage(message)
        }
        viewModel.receipt.observe(this) { receiptText ->
            if (receiptText.isNotBlank()) {
                showReceiptDialog(receiptText)
            }
        }
        viewModel.searchResults.observe(this) { results ->
            searchResultsAdapter.submitList(results)
            binding.cardSearchResults.isVisible = !binding.etSearchName.text.isNullOrBlank() && results.isNotEmpty()
        }
        viewModel.customerName.observe(this) { name ->
            if (binding.etCustomerName.text?.toString() != name) {
                binding.etCustomerName.setText(name)
                binding.etCustomerName.setSelection(binding.etCustomerName.text?.length ?: 0)
            }
        }
        viewModel.isCheckoutInProgress.observe(this) { inProgress ->
            binding.btnPay.isEnabled = !inProgress
            binding.btnCredit.isEnabled = !inProgress
            binding.btnScanBarcode.isEnabled = !inProgress
            binding.etCustomerName.isEnabled = !inProgress
            binding.etSearchName.isEnabled = !inProgress
        }
    }

    override fun onDestroy() {
        toneGenerator.release()
        super.onDestroy()
    }

    private fun addSearchResultToCart(item: ItemEntity) {
        val previousCount = currentCartItemCount()
        viewModel.addToCart(item)
        if (currentCartItemCount() > previousCount) {
            binding.etSearchName.text?.clear()
            flashCartHighlight()
        }
    }

    private fun handleScannedBarcode(barcode: String) {
        pendingScannedItemCount = viewModel.cart.value?.values?.sum() ?: 0
        viewModel.addByBarcode(barcode)
    }

    private fun startScan() {
        if (settingsManager.scannerMode() == ScannerMode.BLUETOOTH) {
            binding.etSearchName.clearFocus()
            binding.etCustomerName.clearFocus()
            binding.btnScanBarcode.requestFocus()
            showMessage(getString(R.string.bluetooth_scan_ready_message))
            return
        }

        showMessage(getString(R.string.scan_ready_message))
        val options = ScanOptions()
            .setDesiredBarcodeFormats(IntentIntegrator.ALL_CODE_TYPES)
            .setPrompt(getString(R.string.inventory_scan_label))
            .setBeepEnabled(false)
            .setOrientationLocked(false)
        scanLauncher.launch(options)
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

    private fun playScanSuccessFeedback() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    }

    private fun flashCartHighlight() {
        binding.viewCartHighlight.animate().cancel()
        binding.viewCartHighlight.alpha = 0f
        binding.viewCartHighlight.animate()
            .alpha(0.38f)
            .setDuration(90L)
            .withEndAction {
                binding.viewCartHighlight.animate()
                    .alpha(0f)
                    .setDuration(220L)
                    .start()
            }
            .start()
    }

    private fun showReceiptDialog(receiptText: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.receipt_title)
            .setMessage(receiptText)
            .setPositiveButton(R.string.print_receipt) { _, _ ->
                startReceiptPrinting(receiptText)
            }
            .setNegativeButton(R.string.close, null)
            .show()
        viewModel.consumeReceipt()
    }

    private fun showMessage(message: String) {
        if (message.isBlank()) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun startReceiptPrinting(receiptText: String) {
        if (hasBluetoothConnectPermission()) {
            showPrinterPicker(receiptText)
            return
        }

        pendingReceiptToPrint = receiptText
        bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }

    private fun showPrinterPicker(receiptText: String) {
        val printers = runCatching { printerManager.pairedPrinters() }
            .getOrElse {
                showMessage(it.message ?: getString(R.string.printer_connection_failed))
                return
            }

        if (printers.isEmpty()) {
            showMessage(getString(R.string.no_paired_printers))
            return
        }

        val printerLabels = printers
            .map { printer -> getString(R.string.printer_option_format, printer.name, printer.address) }
            .toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.select_printer_title)
            .setItems(printerLabels) { _, which ->
                printReceipt(printers[which], receiptText)
            }
            .setNegativeButton(R.string.cancel_action, null)
            .show()
    }

    private fun printReceipt(printer: PairedPrinter, receiptText: String) {
        lifecycleScope.launch {
            val payload = printerManager.buildEscPosReceipt(receiptText)
            val result = withContext(Dispatchers.IO) {
                printerManager.printReceipt(printer.address, payload)
            }

            result.onSuccess {
                showMessage(getString(R.string.receipt_sent_format, printer.name))
            }.onFailure {
                showMessage(it.message ?: getString(R.string.printer_connection_failed))
            }
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun shouldHandleBluetoothScannerInput(): Boolean {
        val focusedView = currentFocus ?: return true
        return focusedView !is TextView || !focusedView.onCheckIsTextEditor()
    }

    private fun currentCartItemCount(): Int = viewModel.cart.value?.values?.sum() ?: 0
}
