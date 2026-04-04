package com.smartsarisari.pos.ui.inventory

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment

class StockInDialog : DialogFragment() {
    private var quantityInput: EditText? = null
    private var stockView: TextView? = null
    private var submitted = false
    private var suggestedQuantity = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        suggestedQuantity = requireArguments().getInt(ARG_DEFAULT_QUANTITY, 1)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val padding = (context.resources.displayMetrics.density * 20).toInt()

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, 0)
        }

        content.addView(
            TextView(context).apply {
                text = "Item Name: ${requireArguments().getString(ARG_ITEM_NAME).orEmpty()}"
            }
        )
        content.addView(
            TextView(context).apply {
                text = "Barcode: ${currentBarcode()}"
            }
        )
        stockView = TextView(context).apply {
            text = "Current Stock: ${requireArguments().getInt(ARG_CURRENT_STOCK)}"
        }
        content.addView(stockView)

        quantityInput = EditText(context).apply {
            hint = "Quantity"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(suggestedQuantity.toString())
            setSelection(text.length)
        }
        content.addView(quantityInput)

        val dialog = AlertDialog.Builder(context)
            .setTitle(if (shouldReactivateOnConfirm()) "Reactivate + Add Stock" else "Stock In")
            .setView(content)
            .setPositiveButton("Confirm", null)
            .setNegativeButton("Cancel") { _, _ -> dismiss() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val quantity = quantityInput?.text?.toString()?.toIntOrNull()
                if (quantity == null || quantity <= 0) {
                    quantityInput?.error = "Enter a quantity greater than 0."
                    return@setOnClickListener
                }

                submitted = true
                parentFragmentManager.setFragmentResult(
                    REQUEST_KEY,
                    bundleOf(
                        RESULT_CONFIRMED to true,
                        RESULT_BARCODE to currentBarcode(),
                        RESULT_QUANTITY to quantity,
                        RESULT_REACTIVATE to shouldReactivateOnConfirm()
                    )
                )
                dismiss()
            }
        }

        return dialog
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (!submitted) {
            parentFragmentManager.setFragmentResult(
                REQUEST_KEY,
                bundleOf(
                    RESULT_CONFIRMED to false,
                    RESULT_BARCODE to currentBarcode()
                )
            )
        }
    }

    fun currentBarcode(): String = requireArguments().getString(ARG_BARCODE).orEmpty()

    fun applySuggestedQuantity(newSuggestedQuantity: Int, currentStock: Int) {
        val delta = (newSuggestedQuantity - suggestedQuantity).coerceAtLeast(0)
        suggestedQuantity = newSuggestedQuantity
        stockView?.text = "Current Stock: $currentStock"

        if (delta <= 0) return

        val currentValue = quantityInput?.text?.toString()?.toIntOrNull() ?: 0
        val updatedValue = (currentValue + delta).coerceAtLeast(newSuggestedQuantity)
        quantityInput?.setText(updatedValue.toString())
        quantityInput?.setSelection(quantityInput?.text?.length ?: 0)
    }

    private fun shouldReactivateOnConfirm(): Boolean =
        requireArguments().getBoolean(ARG_REACTIVATE_ON_CONFIRM, false)

    companion object {
        const val TAG = "stock_in_dialog"
        const val REQUEST_KEY = "stock_in_dialog_request"
        const val RESULT_CONFIRMED = "result_confirmed"
        const val RESULT_BARCODE = "result_barcode"
        const val RESULT_QUANTITY = "result_quantity"
        const val RESULT_REACTIVATE = "result_reactivate"

        private const val ARG_ITEM_NAME = "arg_item_name"
        private const val ARG_BARCODE = "arg_barcode"
        private const val ARG_CURRENT_STOCK = "arg_current_stock"
        private const val ARG_DEFAULT_QUANTITY = "arg_default_quantity"
        private const val ARG_REACTIVATE_ON_CONFIRM = "arg_reactivate_on_confirm"

        fun newInstance(
            itemName: String,
            barcode: String,
            currentStock: Int,
            defaultQuantity: Int,
            reactivateOnConfirm: Boolean
        ): StockInDialog {
            return StockInDialog().apply {
                arguments = bundleOf(
                    ARG_ITEM_NAME to itemName,
                    ARG_BARCODE to barcode,
                    ARG_CURRENT_STOCK to currentStock,
                    ARG_DEFAULT_QUANTITY to defaultQuantity,
                    ARG_REACTIVATE_ON_CONFIRM to reactivateOnConfirm
                )
            }
        }
    }
}
