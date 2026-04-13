package com.smartsarisari.pos.ui.screens.manual

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManualScreen(
    navController: NavController,
    viewModel: androidx.lifecycle.ViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("User Manual", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(Screen.Dashboard.route) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Dashboard")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = Background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Welcome banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryGreen)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "📖 Smart Sari-Sari POS",
                        style = MaterialTheme.typography.titleMedium,
                        color = Surface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap a section below to learn more",
                        style = MaterialTheme.typography.bodySmall,
                        color = Surface.copy(alpha = 0.85f)
                    )
                }
            }

            // ─── 1. Getting Started ────────────────────────────
            ExpandableSection(
                title = "1. Getting Started",
                iconColor = PrimaryGreen,
                containerColor = PrimaryGreenContainer
            ) {
                ManualText(
                    "Welcome to Smart Sari-Sari POS! This app is designed to help you manage your " +
                            "sari-sari store with ease.\n\n" +
                            "When you first open the app, you will see the Dashboard — your central hub. " +
                            "From here you can quickly access the Point of Sale, manage your Inventory, " +
                            "view Credits (Utang), check Reports, and adjust Settings.\n\n" +
                            "The Dashboard shows you a quick overview of today's sales, top-selling items, " +
                            "and alerts for low or out-of-stock items."
                )
            }

            // ─── 2. Point of Sale ──────────────────────────────
            ExpandableSection(
                title = "2. Point of Sale",
                iconColor = SecondaryBlue,
                containerColor = SecondaryBlueContainer
            ) {
                ManualText(
                    "The POS screen is where you ring up customer purchases.\n\n" +
                            "• SEARCH PRODUCTS: Use the search bar at the top to find items by name or barcode. " +
                            "Results appear as you type.\n\n" +
                            "• ADD TO CART: Tap on any product to add it to the cart. You can adjust quantities " +
                            "using the + and − buttons. The cart total updates automatically.\n\n" +
                            "• PROCESS PAYMENT: Once all items are added, tap the \"Pay\" button. Enter the " +
                            "customer's name (optional for cash), and select:\n" +
                            "   – Cash: Payment is recorded immediately and stock is deducted.\n" +
                            "   – Credit (Utang): The transaction is recorded as pending. The customer's " +
                            "balance will appear in the Credits screen until settled.\n\n" +
                            "• CLEAR CART: Tap the cart icon or the clear button to remove all items."
                )
            }

            // ─── 3. Inventory Management ───────────────────────
            ExpandableSection(
                title = "3. Inventory Management",
                iconColor = PrimaryGreen,
                containerColor = PrimaryGreenContainer
            ) {
                ManualText(
                    "The Inventory screen lets you manage your store's product catalog.\n\n" +
                            "• VIEW ITEMS: All active items are displayed in a searchable list. Each item " +
                            "shows its name, price, category, and current stock level.\n\n" +
                            "• ADD A NEW ITEM: Tap the \"+\" button. Fill in the item name, price, initial " +
                            "stock, category, and optionally a barcode. Tap \"Save Item\" to add it.\n\n" +
                            "• EDIT AN ITEM: Tap on any item in the list, then tap the edit icon. You can " +
                            "change the name, price, and category. Note: stock cannot be edited directly here.\n\n" +
                            "• STOCK IN: To increase an item's stock, tap on it and select \"Stock In\". " +
                            "Enter the quantity to add.\n\n" +
                            "• DEACTIVATE: If you no longer sell an item, tap it and select \"Deactivate\". " +
                            "Deactivated items are hidden from the POS but remain in your records."
                )
            }

            // ─── 4. Credits (Utang) ───────────────────────────
            ExpandableSection(
                title = "4. Credits (Utang)",
                iconColor = WarningAmber,
                containerColor = WarningAmberContainer
            ) {
                ManualText(
                    "The Credits screen tracks all pending credit (utang) transactions.\n\n" +
                            "• RECORDING CREDIT: When processing a sale, select \"Credit\" as the payment " +
                            "type and enter the customer's name. The transaction is recorded as pending.\n\n" +
                            "• VIEWING CREDITS: The Credits screen lists all unsettled transactions, showing " +
                            "the customer name, date, items purchased, and total amount owed.\n\n" +
                            "• SETTLING PAYMENT: When a customer pays their balance, find their transaction " +
                            "in the list and tap \"Settle\". The transaction will be marked as paid and " +
                            "removed from the pending list.\n\n" +
                            "• TIP: You can search credits by customer name using the search bar."
                )
            }

            // ─── 5. Reports ────────────────────────────────────
            ExpandableSection(
                title = "5. Reports",
                iconColor = SecondaryBlue,
                containerColor = SecondaryBlueContainer
            ) {
                ManualText(
                    "The Reports screen gives you a comprehensive view of your store's performance.\n\n" +
                            "• INCOME BREAKDOWN: See your total income for Today, This Week, This Month, " +
                            "and This Year at a glance. Today's amount is highlighted in green.\n\n" +
                            "• DAILY INCOME CHART: A visual bar chart shows your income over the last 7 days. " +
                            "Today's bar is highlighted. This helps you spot trends and busy days.\n\n" +
                            "• TOP 5 SELLERS: See which products are selling the most, ranked by total " +
                            "units sold. The #1 seller has a green badge.\n\n" +
                            "• OUT OF STOCK ALERTS: If any items have zero stock, they are listed here with " +
                            "a red badge so you can restock quickly."
                )
            }

            // ─── 6. Settings ───────────────────────────────────
            ExpandableSection(
                title = "6. Settings",
                iconColor = PrimaryGreen,
                containerColor = PrimaryGreenContainer
            ) {
                ManualText(
                    "The Settings screen allows you to customize the app to your store's needs.\n\n" +
                            "• STORE INFORMATION: Set your store name, owner name, contact number, and " +
                            "address. These details appear on receipts.\n\n" +
                            "• RECEIPT CUSTOMIZATION: Customize the header and footer messages printed " +
                            "on receipts. You can also enable auto-print to automatically print receipts " +
                            "after each sale.\n\n" +
                            "• INVENTORY ALERTS: Set a low stock threshold (1–50). When an item's stock " +
                            "falls below this number, it will be flagged on the dashboard.\n\n" +
                            "• NOTIFICATIONS: Toggle sound effects and low stock notifications on or off.\n\n" +
                            "• BACKUP & RESTORE: Export your data to a file or import from a backup. " +
                            "(Note: This feature requires compatible hardware.)\n\n" +
                            "• ABOUT: View app version and information.\n\n" +
                            "• DANGER ZONE: Use \"Clear All Data\" to reset the app. This permanently " +
                            "deletes everything — use with caution!"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ─── Helper Composables ──────────────────────────────────────

@Composable
private fun ExpandableSection(
    title: String,
    iconColor: Color,
    containerColor: Color,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            // Clickable header
            Surface(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Colored dot indicator
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(iconColor, RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = TextSubdued,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderDefault)

            // Expandable content
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(containerColor.copy(alpha = 0.3f))
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ManualText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = TextPrimary,
        lineHeight = 20.sp,
        modifier = Modifier.fillMaxWidth()
    )
}
