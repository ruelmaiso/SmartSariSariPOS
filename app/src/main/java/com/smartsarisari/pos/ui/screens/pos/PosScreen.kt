package com.smartsarisari.pos.ui.screens.pos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.filled.BarcodeReader
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.smartsarisari.pos.data.entity.Item
import com.smartsarisari.pos.data.entity.TransactionItem
import com.smartsarisari.pos.data.repository.CartItemData
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.Background
import com.smartsarisari.pos.ui.theme.BorderDefault
import com.smartsarisari.pos.ui.theme.CriticalRed
import com.smartsarisari.pos.ui.theme.PrimaryGreen
import com.smartsarisari.pos.ui.theme.PrimaryGreenContainer
import com.smartsarisari.pos.ui.theme.SecondaryBlue
import com.smartsarisari.pos.ui.theme.Surface
import com.smartsarisari.pos.ui.theme.TextDisabled
import com.smartsarisari.pos.ui.theme.TextPrimary
import com.smartsarisari.pos.ui.theme.TextSubdued
import com.smartsarisari.pos.ui.theme.WarningAmber
import com.smartsarisari.pos.ui.viewmodel.PosViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)

// ─── Receipt data holder ──────────────────────────────────────

private data class ReceiptInfo(
    val txnId: Long,
    val date: String,
    val customerName: String?,
    val paymentType: String,
    val items: List<TransactionItem>,
    val itemNames: Map<Long, String>,
    val total: Double
)

// ─── Main POS Screen ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    val searchResults by viewModel.searchResults.collectAsState()
    val cartItems by viewModel.cart.collectAsState()
    val cartTotal by viewModel.cartTotal.collectAsState()
    val cartItemCount by viewModel.cartItemCount.collectAsState()
    val lastTransactionId by viewModel.lastTransactionId.collectAsState()
    val toastMessage by viewModel.toast.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var showSearchDropdown by remember { mutableStateOf(false) }
    var showReceiptDialog by remember { mutableStateOf(false) }
    var lastPaymentType by remember { mutableStateOf("Cash") }

    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var receiptInfo by remember { mutableStateOf<ReceiptInfo?>(null) }

    // Observe barcode scan result
    LaunchedEffect(Unit) {
        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.getStateFlow<String?>("scanned_barcode", null)
            ?.collect { barcode ->
                if (barcode != null) {
                    viewModel.findAndAddToCartByBarcode(barcode)
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.remove<String>("scanned_barcode")
                }
            }
    }

    // Show toast
    LaunchedEffect(toastMessage) {
        if (toastMessage.visible) {
            snackbarHostState.showSnackbar(toastMessage.message)
        }
    }

    // When a transaction is completed, fetch details and show receipt
    LaunchedEffect(lastTransactionId) {
        val txId = lastTransactionId ?: return@LaunchedEffect
        val txItems = viewModel.getTransactionItems(txId)
        val dateFormat = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())
        val dateStr = dateFormat.format(Date())

        // Resolve item names
        val itemNames = mutableMapOf<Long, String>()
        txItems.forEach { txItem ->
            if (!itemNames.containsKey(txItem.itemId)) {
                itemNames[txItem.itemId] = viewModel.getItemById(txItem.itemId)?.name
                    ?: "Item #${txItem.itemId}"
            }
        }

        receiptInfo = ReceiptInfo(
            txnId = txId,
            date = dateStr,
            customerName = customerName.ifBlank { null },
            paymentType = lastPaymentType,
            items = txItems,
            itemNames = itemNames,
            total = txItems.sumOf { it.subtotal }
        )
        showReceiptDialog = true
        customerName = ""
        viewModel.consumeLastTransactionId()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Point of Sale",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(Screen.Dashboard.route) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        bottomBar = {
            CheckoutBottomPanel(
                customerName = customerName,
                onCustomerNameChange = { customerName = it },
                cartTotal = cartTotal,
                cartItemCount = cartItemCount,
                onPayCash = {
                    if (cartItems.isEmpty()) {
                        viewModel.showToast("Cart is empty")
                        return@CheckoutBottomPanel
                    }
                    lastPaymentType = "Cash"
                    viewModel.createPaidTransaction(customerName.ifBlank { null })
                },
                onCredit = {
                    if (cartItems.isEmpty()) {
                        viewModel.showToast("Cart is empty")
                        return@CheckoutBottomPanel
                    }
                    if (customerName.isBlank()) {
                        viewModel.showToast("Customer name is required for credit")
                        return@CheckoutBottomPanel
                    }
                    lastPaymentType = "Credit"
                    viewModel.createCreditTransaction(customerName)
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Search bar
            SearchBarSection(
                query = searchQuery,
                onQueryChange = { newQuery ->
                    searchQuery = newQuery
                    viewModel.searchItems(newQuery)
                    showSearchDropdown = newQuery.isNotBlank()
                },
                showDropdown = showSearchDropdown && searchResults.isNotEmpty(),
                searchResults = searchResults,
                onAddToCart = { item ->
                    viewModel.addToCart(item)
                    viewModel.showToast("${item.name} added to cart")
                },
                onDismissDropdown = {
                    showSearchDropdown = false
                    focusManager.clearFocus()
                },
                onScanBarcode = {
                    navController.navigate(Screen.BarcodeScanner.route)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Cart section
            CartSection(
                cartItems = cartItems,
                cartTotal = cartTotal,
                cartItemCount = cartItemCount,
                onUpdateQuantity = { itemId, qty -> viewModel.updateCartQuantity(itemId, qty) },
                onRemoveItem = { itemId -> viewModel.removeFromCart(itemId) },
                onClearCart = { viewModel.clearCart() }
            )
        }
    }

    // Receipt Dialog
    if (showReceiptDialog && receiptInfo != null) {
        ReceiptDialog(
            receiptInfo = receiptInfo!!,
            onDismiss = {
                showReceiptDialog = false
                receiptInfo = null
            },
            onPrintReceipt = { viewModel.showToast("Receipt sent to printer") },
            onDone = {
                showReceiptDialog = false
                receiptInfo = null
            }
        )
    }
}

// ─── Search Bar Section ───────────────────────────────────────

@Composable
private fun SearchBarSection(
    query: String,
    onQueryChange: (String) -> Unit,
    showDropdown: Boolean,
    searchResults: List<Item>,
    onAddToCart: (Item) -> Unit,
    onDismissDropdown: () -> Unit,
    onScanBarcode: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = {
                Text(
                    "Search item by name or barcode...",
                    color = TextDisabled,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = TextSubdued,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Barcode scan button
                    IconButton(onClick = onScanBarcode) {
                        Icon(
                            Icons.Default.BarcodeReader,
                            contentDescription = "Scan barcode",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = TextSubdued
                            )
                        }
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { /* already searching live */ }),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = BorderDefault,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface,
                cursorColor = PrimaryGreen
            )
        )

        // Search results dropdown
        AnimatedVisibility(visible = showDropdown) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(searchResults, key = { it.itemId }) { item ->
                        SearchItemRow(
                            item = item,
                            onAdd = { onAddToCart(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchItemRow(
    item: Item,
    onAdd: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAdd() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.barcode,
                        fontSize = 11.sp,
                        color = TextSubdued,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Stock: ${item.stock}",
                        fontSize = 11.sp,
                        color = when {
                            item.stock <= 0 -> CriticalRed
                            item.stock <= 5 -> WarningAmber
                            else -> TextSubdued
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPeso(item.price),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                IconButton(
                    onClick = onAdd,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Outlined.AddCircle,
                        contentDescription = "Add to cart",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp),
            color = BorderDefault,
            thickness = 0.5.dp
        )
    }
}

// ─── Cart Section ─────────────────────────────────────────────

@Composable
private fun CartSection(
    cartItems: List<CartItemData>,
    cartTotal: Double,
    cartItemCount: Int,
    onUpdateQuantity: (Long, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearCart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Cart header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ShoppingCart,
                    contentDescription = null,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Current Cart",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                if (cartItemCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Badge(containerColor = PrimaryGreen, contentColor = Color.White) {
                        Text(
                            "$cartItemCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (cartItems.isNotEmpty()) {
                TextButton(onClick = onClearCart) {
                    Text(
                        "Clear Cart",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = CriticalRed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = TextDisabled,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Your cart is empty", fontSize = 15.sp, color = TextSubdued)
                    Text(
                        "Search for items above to add them here",
                        fontSize = 13.sp,
                        color = TextDisabled
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(cartItems, key = { it.itemId }) { cartItem ->
                    CartItemCard(
                        item = cartItem,
                        onUpdateQuantity = onUpdateQuantity,
                        onRemove = { onRemoveItem(cartItem.itemId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItemData,
    onUpdateQuantity: (Long, Int) -> Unit,
    onRemove: () -> Unit
) {
    val lineTotal = item.price * item.quantity

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top row: name + trash
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatPeso(item.price)} each",
                        fontSize = 12.sp,
                        color = TextSubdued
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove item",
                        tint = CriticalRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom row: quantity stepper + line total
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Quantity stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Minus
                    Surface(
                        shape = CircleShape,
                        color = BorderDefault,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "−",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.clickable {
                                    onUpdateQuantity(item.itemId, item.quantity - 1)
                                }
                            )
                        }
                    }

                    // Quantity display
                    Text(
                        text = "${item.quantity}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.width(32.dp),
                        textAlign = TextAlign.Center
                    )

                    // Plus
                    Surface(
                        shape = CircleShape,
                        color = PrimaryGreenContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryGreen,
                                modifier = Modifier.clickable(enabled = item.quantity < item.stock) {
                                    onUpdateQuantity(item.itemId, item.quantity + 1)
                                }
                            )
                        }
                    }

                    if (item.quantity >= item.stock) {
                        Text(
                            text = "(max)",
                            fontSize = 11.sp,
                            color = WarningAmber,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Line total
                Text(
                    text = formatPeso(lineTotal),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGreen
                )
            }
        }
    }
}

// ─── Checkout Bottom Panel ────────────────────────────────────

@Composable
private fun CheckoutBottomPanel(
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    cartTotal: Double,
    cartItemCount: Int,
    onPayCash: () -> Unit,
    onCredit: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Customer name input
            OutlinedTextField(
                value = customerName,
                onValueChange = onCustomerNameChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Customer name (optional)", fontSize = 13.sp, color = TextDisabled)
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = BorderDefault,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    cursorColor = PrimaryGreen
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Total + buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total", fontSize = 12.sp, color = TextSubdued, fontWeight = FontWeight.Medium)
                    Text(
                        formatPeso(cartTotal),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGreen
                    )
                    if (cartItemCount > 0) {
                        Text(
                            "$cartItemCount item${if (cartItemCount > 1) "s" else ""}",
                            fontSize = 11.sp,
                            color = TextDisabled
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Credit / Utang button
                    OutlinedButton(
                        onClick = onCredit,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, CriticalRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalRed),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text("Lista / Utang", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Pay Cash button
                    Button(
                        onClick = onPayCash,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text("Pay Cash", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ─── Receipt Dialog ───────────────────────────────────────────

@Composable
private fun ReceiptDialog(
    receiptInfo: ReceiptInfo,
    onDismiss: () -> Unit,
    onPrintReceipt: () -> Unit,
    onDone: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Title
                Text(
                    "Receipt",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = BorderDefault, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Transaction info
                InfoRow(label = "Date", value = receiptInfo.date)
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Transaction #", value = "#${receiptInfo.txnId}")
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Customer", value = receiptInfo.customerName ?: "Walk-in")
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Payment", value = receiptInfo.paymentType)

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BorderDefault, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Items header
                Text("Items", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSubdued)
                Spacer(modifier = Modifier.height(6.dp))

                // Items list
                receiptInfo.items.forEach { txItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                receiptInfo.itemNames[txItem.itemId] ?: "Item #${txItem.itemId}",
                                fontSize = 13.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${txItem.quantity} × ${formatPeso(txItem.price)}",
                                fontSize = 11.sp,
                                color = TextSubdued
                            )
                        }
                        Text(
                            formatPeso(txItem.subtotal),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = BorderDefault, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                // Total
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TOTAL", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        formatPeso(receiptInfo.total),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGreen
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrintReceipt,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SecondaryBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryBlue)
                    ) {
                        Text("Print Receipt", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDone,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Text("Done", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextSubdued)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    }
}
