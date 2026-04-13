package com.smartsarisari.pos.ui.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsarisari.pos.data.entity.Transaction
import com.smartsarisari.pos.data.entity.TransactionItem
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.*
import com.smartsarisari.pos.ui.viewmodel.PosViewModel

// ─── Helper Functions ──────────────────────────────────────────────

fun formatPeso(amount: Double): String = "\u20B1%,.2f".format(amount)

fun formatDate(timestamp: Long): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    return "%02d/%02d/%04d".format(
        cal.get(java.util.Calendar.MONTH) + 1,
        cal.get(java.util.Calendar.DAY_OF_MONTH),
        cal.get(java.util.Calendar.YEAR)
    )
}

fun formatTime(timestamp: Long): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    var hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val minute = cal.get(java.util.Calendar.MINUTE)
    val ampm = if (hour >= 12) "PM" else "AM"
    hour = hour % 12
    if (hour == 0) hour = 12
    return "%d:%02d %s".format(hour, minute, ampm)
}

// ─── Main Screen ───────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    navController: androidx.navigation.NavController,
    viewModel: PosViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    val allTransactions by viewModel.allTransactions.collectAsState()

    // Debounced search
    LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(300)
        if (searchQuery.isBlank()) {
            searchResults = emptyList()
        } else {
            searchResults = viewModel.searchTransactions(searchQuery)
        }
    }

    // Sorted newest first, search results override
    val displayTransactions = if (searchQuery.isBlank()) {
        allTransactions.sortedByDescending { it.createdAt }
    } else {
        searchResults.sortedByDescending { it.createdAt }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Transaction History",
                        fontWeight = FontWeight.Bold,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
        },
        containerColor = Background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = {
                    Text(
                        "Search by customer name...",
                        color = TextDisabled,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = TextSubdued,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Text(
                                "Clear",
                                color = SecondaryBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SecondaryBlue,
                    unfocusedBorderColor = BorderDefault,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    cursorColor = SecondaryBlue
                ),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
            )

            if (displayTransactions.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Receipt,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = TextDisabled
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No transactions found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSubdued
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Completed sales and credit transactions will appear here",
                            fontSize = 14.sp,
                            color = TextDisabled
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayTransactions, key = { it.transactionId }) { transaction ->
                        TransactionCardItem(transaction = transaction)
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

// ─── Transaction Card Item ─────────────────────────────────────────

@Composable
private fun TransactionCardItem(transaction: Transaction) {
    var showDetailDialog by remember { mutableStateOf(false) }

    if (showDetailDialog) {
        TransactionDetailDialog(
            transaction = transaction,
            onDismiss = { showDetailDialog = false }
        )
    }

    val isPaid = transaction.status == "PAID"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isPaid) Modifier
                else Modifier
            ),
        onClick = { showDetailDialog = true },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header row: txn id + customer name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${transaction.transactionId} \u00B7 ${transaction.customerName ?: "Walk-in"}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Date and time
            Text(
                text = "${formatDate(transaction.createdAt)} at ${formatTime(transaction.createdAt)}",
                fontSize = 12.sp,
                color = TextSubdued
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom row: total, status pill, payment type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatPeso(transaction.totalAmount),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Payment type pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SecondaryBlueContainer
                    ) {
                        Text(
                            text = transaction.paymentType,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryBlue,
                            letterSpacing = 0.3.sp
                        )
                    }

                    // Status pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isPaid) PrimaryGreenContainer else CriticalRedContainer
                    ) {
                        Text(
                            text = if (isPaid) "Paid" else "Credit",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaid) PrimaryGreen else CriticalRed,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }
    }
}

// ─── Transaction Detail Dialog ─────────────────────────────────────

@Composable
private fun TransactionDetailDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    viewModel: PosViewModel = viewModel()
) {
    var txItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }

    LaunchedEffect(transaction.transactionId) {
        txItems = viewModel.getTransactionItems(transaction.transactionId)
    }

    val isPaid = transaction.status == "PAID"

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Dialog title with status and payment pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaction Details",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Status pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isPaid) PrimaryGreenContainer else CriticalRedContainer
                        ) {
                            Text(
                                text = if (isPaid) "Paid" else "Credit",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPaid) PrimaryGreen else CriticalRed,
                                letterSpacing = 0.3.sp
                            )
                        }

                        // Payment pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SecondaryBlueContainer
                        ) {
                            Text(
                                text = transaction.paymentType,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryBlue,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Info rows
                DetailRow(label = "Transaction #", value = transaction.transactionId.toString())
                Spacer(modifier = Modifier.height(6.dp))
                DetailRow(
                    label = "Customer",
                    value = transaction.customerName ?: "Walk-in"
                )
                Spacer(modifier = Modifier.height(6.dp))
                DetailRow(
                    label = "Date",
                    value = "${formatDate(transaction.createdAt)} at ${formatTime(transaction.createdAt)}"
                )

                // Paid date (if applicable)
                if (transaction.paidAt != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    DetailRow(
                        label = "Paid On",
                        value = "${formatDate(transaction.paidAt)} at ${formatTime(transaction.paidAt)}"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Items header
                Text(
                    text = "Items",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSubdued
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Items list
                if (txItems.isEmpty()) {
                    Text(
                        text = "Loading items...",
                        fontSize = 13.sp,
                        color = TextDisabled
                    )
                } else {
                    // Column header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Background, RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Item",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSubdued,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Qty",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSubdued
                        )
                        Text(
                            "Price",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSubdued
                        )
                        Text(
                            "Subtotal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSubdued,
                            textAlign = TextAlign.End
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    txItems.forEachIndexed { index, item ->
                        var itemName by remember(item.itemId) { mutableStateOf("Loading...") }
                        LaunchedEffect(item.itemId) {
                            itemName = viewModel.getItemById(item.itemId)?.name ?: "Unknown Item"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = itemName,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.quantity}x",
                                fontSize = 13.sp,
                                color = TextSubdued,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatPeso(item.price),
                                fontSize = 13.sp,
                                color = TextSubdued,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatPeso(item.subtotal),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary,
                                textAlign = TextAlign.End
                            )
                        }

                        if (index < txItems.lastIndex) {
                            HorizontalDivider(
                                color = BorderDefault,
                                thickness = 0.5.dp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Total
                HorizontalDivider(color = BorderDefault, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSubdued
                    )
                    Text(
                        text = formatPeso(transaction.totalAmount),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGreen
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Close button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Surface
                    )
                ) {
                    Text(
                        "Close",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─── Detail Row Helper ─────────────────────────────────────────────

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextSubdued
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
