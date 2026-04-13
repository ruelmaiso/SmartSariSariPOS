package com.smartsarisari.pos.ui.screens.credits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.launch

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
fun CreditsScreen(
    navController: androidx.navigation.NavController,
    viewModel: PosViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    val pendingCredits by viewModel.pendingCredits.collectAsState()
    val scope = rememberCoroutineScope()

    // Debounced search
    LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(300)
        if (searchQuery.isBlank()) {
            searchResults = emptyList()
        } else {
            searchResults = viewModel.searchTransactions(searchQuery)
                .filter { it.status == "PENDING_CREDIT" }
        }
    }

    val displayCredits = if (searchQuery.isBlank()) pendingCredits else searchResults

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Credits (Utang)",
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

            if (displayCredits.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CreditCard,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = TextDisabled
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No pending credits",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSubdued
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Credits owed by customers will appear here",
                            fontSize = 14.sp,
                            color = TextDisabled
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayCredits, key = { it.transactionId }) { credit ->
                        CreditCardItem(
                            transaction = credit,
                            onViewDetails = { /* handled below */ },
                            onMarkPaid = {
                                viewModel.settleCredit(credit.transactionId)
                            }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

// ─── Credit Card Item ──────────────────────────────────────────────

@Composable
private fun CreditCardItem(
    transaction: Transaction,
    onViewDetails: () -> Unit,
    onMarkPaid: () -> Unit
) {
    var showDetailDialog by remember { mutableStateOf(false) }

    if (showDetailDialog) {
        CreditDetailDialog(
            transaction = transaction,
            onDismiss = { showDetailDialog = false },
            onSettle = {
                onMarkPaid()
                showDetailDialog = false
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        border = BorderStroke(1.5.dp, CriticalRed.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Customer name and date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.customerName ?: "Walk-in Customer",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${formatDate(transaction.createdAt)} at ${formatTime(transaction.createdAt)}",
                        fontSize = 13.sp,
                        color = TextSubdued
                    )
                }

                // Status pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CriticalRedContainer
                ) {
                    Text(
                        text = "UNPAID",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CriticalRed,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Amount row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Amount Due",
                    fontSize = 14.sp,
                    color = TextSubdued
                )
                Text(
                    text = formatPeso(transaction.totalAmount),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CriticalRed
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // View Details button
                OutlinedButton(
                    onClick = { showDetailDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SecondaryBlue),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SecondaryBlue
                    )
                ) {
                    Text(
                        "View Details",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Mark as Paid button
                Button(
                    onClick = onMarkPaid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Surface
                    )
                ) {
                    Text(
                        "Mark as Paid",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─── Credit Detail Dialog ──────────────────────────────────────────

@Composable
private fun CreditDetailDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onSettle: () -> Unit,
    viewModel: PosViewModel = viewModel()
) {
    var txItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(transaction.transactionId) {
        txItems = viewModel.getTransactionItems(transaction.transactionId)
    }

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
                // Dialog title
                Text(
                    text = "Credit Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Info rows
                DetailRow(label = "Customer", value = transaction.customerName ?: "Walk-in Customer")
                Spacer(modifier = Modifier.height(6.dp))
                DetailRow(label = "Date", value = "${formatDate(transaction.createdAt)} at ${formatTime(transaction.createdAt)}")
                Spacer(modifier = Modifier.height(6.dp))
                DetailRow(label = "Transaction #", value = transaction.transactionId.toString())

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
                    // Header row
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
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    txItems.forEach { item ->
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
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }

                        if (item != txItems.last()) {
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
                        text = "Total Amount Due",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSubdued
                    )
                    Text(
                        text = formatPeso(transaction.totalAmount),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CriticalRed
                    )
                }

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
                        Text("Close", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = onSettle,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryGreen,
                            contentColor = Surface
                        )
                    ) {
                        Text("Settle Credit", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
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
