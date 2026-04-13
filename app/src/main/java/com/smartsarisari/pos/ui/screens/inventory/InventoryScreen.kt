package com.smartsarisari.pos.ui.screens.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarcodeReader
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.smartsarisari.pos.data.entity.Item
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.Background
import com.smartsarisari.pos.ui.theme.CriticalRed
import com.smartsarisari.pos.ui.theme.CriticalRedContainer
import com.smartsarisari.pos.ui.theme.PrimaryGreen
import com.smartsarisari.pos.ui.theme.PrimaryGreenContainer
import com.smartsarisari.pos.ui.theme.Surface
import com.smartsarisari.pos.ui.theme.TextDisabled
import com.smartsarisari.pos.ui.theme.TextPrimary
import com.smartsarisari.pos.ui.theme.TextSubdued
import com.smartsarisari.pos.ui.theme.WarningAmber
import com.smartsarisari.pos.ui.theme.WarningAmberContainer
import com.smartsarisari.pos.ui.viewmodel.PosViewModel

private fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)

// ─── Filter enum ──────────────────────────────────────────────

private enum class InventoryFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

// ─── Main Inventory Screen ────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    val allItems by viewModel.allItems.collectAsState()
    val toastMessage by viewModel.toast.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InventoryFilter.ALL) }

    // Stock-in dialog state
    var showStockInDialog by remember { mutableStateOf(false) }
    var stockInItem by remember { mutableStateOf<Item?>(null) }
    var stockInQuantity by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    // Observe barcode scan result
    LaunchedEffect(Unit) {
        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.getStateFlow<String?>("scanned_barcode", null)
            ?.collect { barcode ->
                if (barcode != null) {
                    searchQuery = barcode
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

    // Filter items based on search and status filter
    val filteredItems = remember(allItems, searchQuery, selectedFilter) {
        allItems.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                    item.name.contains(searchQuery, ignoreCase = true) ||
                    item.barcode.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                InventoryFilter.ALL -> true
                InventoryFilter.ACTIVE -> item.status == "ACTIVE"
                InventoryFilter.INACTIVE -> item.status == "INACTIVE"
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Inventory",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(Screen.Dashboard.route) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { navController.navigate(Screen.AddItem.route) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 12.dp, vertical = 6.dp
                        ),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = {
                    Text("Search by name, barcode, or category...", color = TextDisabled, fontSize = 14.sp)
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = TextSubdued, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    IconButton(onClick = {
                        navController.navigate(Screen.BarcodeScanner.route)
                    }) {
                        Icon(
                            Icons.Default.BarcodeReader,
                            contentDescription = "Scan barcode",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = BorderDefault,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    cursorColor = PrimaryGreen
                )
            )

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryFilter.values().forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                filter.label,
                                fontSize = 13.sp,
                                fontWeight = if (selectedFilter == filter) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryGreenContainer,
                            selectedLabelColor = PrimaryGreen,
                            containerColor = Surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedFilter == filter) PrimaryGreen else BorderDefault
                        )
                    )
                }

                // Item count
                Text(
                    "${filteredItems.size} items",
                    fontSize = 12.sp,
                    color = TextSubdued,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(start = 4.dp)
                )
            }

            // Items list
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No items found", fontSize = 16.sp, color = TextSubdued)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            if (searchQuery.isNotBlank()) "Try a different search term" else "Tap \"+ Add Item\" to get started",
                            fontSize = 13.sp,
                            color = TextDisabled
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp, vertical = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredItems, key = { it.itemId }) { item ->
                        InventoryItemCard(
                            item = item,
                            onCardClick = {
                                navController.navigate(Screen.EditItem.createRoute(item.itemId))
                            },
                            onStockIn = {
                                stockInItem = item
                                stockInQuantity = ""
                                showStockInDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    // Stock-In Dialog
    if (showStockInDialog && stockInItem != null) {
        StockInDialog(
            item = stockInItem!!,
            quantity = stockInQuantity,
            onQuantityChange = { stockInQuantity = it },
            onDismiss = {
                showStockInDialog = false
                stockInItem = null
                stockInQuantity = ""
            },
            onConfirm = {
                val qty = stockInQuantity.toIntOrNull()
                if (qty == null || qty <= 0) {
                    viewModel.showToast("Enter a valid quantity")
                    return@StockInDialog
                }
                viewModel.stockIn(stockInItem!!.itemId, qty)
                showStockInDialog = false
                stockInItem = null
                stockInQuantity = ""
            }
        )
    }
}

// ─── Inventory Item Card ──────────────────────────────────────

@Composable
private fun InventoryItemCard(
    item: Item,
    onCardClick: () -> Unit,
    onStockIn: () -> Unit
) {
    val isActive = item.status == "ACTIVE"
    val stockColor = when {
        item.stock <= 0 -> CriticalRed
        item.stock <= 5 -> WarningAmber
        else -> PrimaryGreen
    }
    val stockBgColor = when {
        item.stock <= 0 -> CriticalRedContainer
        item.stock <= 5 -> WarningAmberContainer
        else -> PrimaryGreenContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: Name + Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(isActive = isActive)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Row 2: Barcode
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.barcode,
                    fontSize = 12.sp,
                    color = TextSubdued,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 3: Category, Stock badge, Price, Stock In button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Background
                    ) {
                        Text(
                            text = item.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSubdued,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    // Stock badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stockBgColor
                    ) {
                        Text(
                            text = if (item.stock <= 0) "Out of stock" else "Stock: ${item.stock}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = stockColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatPeso(item.price),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stock In button
            Button(
                onClick = onStockIn,
                modifier = Modifier.align(Alignment.End),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp, vertical = 6.dp
                )
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Stock In", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ─── Status Pill ──────────────────────────────────────────────

@Composable
private fun StatusPill(isActive: Boolean) {
    val bgColor = if (isActive) PrimaryGreenContainer else CriticalRedContainer
    val textColor = if (isActive) PrimaryGreen else CriticalRed
    val label = if (isActive) "Active" else "Inactive"

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

// ─── Stock In Dialog ──────────────────────────────────────────

@Composable
private fun StockInDialog(
    item: Item,
    quantity: String,
    onQuantityChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Title
                Text(
                    "Stock In",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Item name
                Text("Item", fontSize = 12.sp, color = TextSubdued, fontWeight = FontWeight.Medium)
                Text(
                    item.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Current stock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Current Stock", fontSize = 14.sp, color = TextSubdued)
                    val stockColor = when {
                        item.stock <= 0 -> CriticalRed
                        item.stock <= 5 -> WarningAmber
                        else -> PrimaryGreen
                    }
                    Text(
                        "${item.stock} units",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = stockColor
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quantity input
                OutlinedTextField(
                    value = quantity,
                    onValueChange = onQuantityChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Quantity to add", fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        unfocusedBorderColor = BorderDefault,
                        focusedContainerColor = Surface,
                        unfocusedContainerColor = Surface,
                        cursorColor = PrimaryGreen
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderDefault),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSubdued)
                    ) {
                        Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Text("Add Stock", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
