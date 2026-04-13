package com.smartsarisari.pos.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.*
import com.smartsarisari.pos.ui.viewmodel.PosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var storeName by remember(settings) { mutableStateOf(settings.storeName) }
    var ownerName by remember(settings) { mutableStateOf(settings.ownerName) }
    var contactNumber by remember(settings) { mutableStateOf(settings.contactNumber) }
    var storeAddress by remember(settings) { mutableStateOf(settings.storeAddress) }
    var receiptHeader by remember(settings) { mutableStateOf(settings.receiptHeader) }
    var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooter) }
    var lowStockThreshold by remember(settings) { mutableStateOf(settings.lowStockThreshold.toString()) }
    var autoPrintReceipt by remember(settings) { mutableStateOf(settings.autoPrintReceipt) }
    var soundEnabled by remember(settings) { mutableStateOf(settings.soundEnabled) }
    var notificationsEnabled by remember(settings) { mutableStateOf(settings.notificationsEnabled) }

    var showClearDataDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate(Screen.Dashboard.route) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Dashboard")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = TextPrimary
                ),
                actions = {
                    IconButton(onClick = { navController.navigate("manual") }) {
                        Icon(Icons.Default.MenuBook, contentDescription = "User Manual")
                    }
                }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ─── 1. Store Information ─────────────────────────
            SettingsSectionCard(title = "Store Information", icon = Icons.Default.Store) {
                SettingsTextField(
                    label = "Store Name",
                    value = storeName,
                    onValueChange = {
                        storeName = it
                        viewModel.updateStoreName(it)
                        Toast.makeText(context, "Store name updated", Toast.LENGTH_SHORT).show()
                    }
                )
                SettingsTextField(
                    label = "Owner Name",
                    value = ownerName,
                    onValueChange = {
                        ownerName = it
                        viewModel.updateOwnerName(it)
                        Toast.makeText(context, "Owner name updated", Toast.LENGTH_SHORT).show()
                    }
                )
                SettingsTextField(
                    label = "Contact Number",
                    value = contactNumber,
                    onValueChange = {
                        contactNumber = it
                        viewModel.updateContactNumber(it)
                        Toast.makeText(context, "Contact number updated", Toast.LENGTH_SHORT).show()
                    },
                    keyboardType = KeyboardType.Phone
                )
                SettingsTextField(
                    label = "Store Address",
                    value = storeAddress,
                    onValueChange = {
                        storeAddress = it
                        viewModel.updateStoreAddress(it)
                        Toast.makeText(context, "Store address updated", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // ─── 2. Receipt Customization ─────────────────────
            SettingsSectionCard(title = "Receipt Customization") {
                SettingsTextField(
                    label = "Header Message",
                    value = receiptHeader,
                    onValueChange = {
                        receiptHeader = it
                        viewModel.updateReceiptHeader(it)
                        Toast.makeText(context, "Receipt header updated", Toast.LENGTH_SHORT).show()
                    },
                    singleLine = false
                )
                SettingsTextField(
                    label = "Footer Message",
                    value = receiptFooter,
                    onValueChange = {
                        receiptFooter = it
                        viewModel.updateReceiptFooter(it)
                        Toast.makeText(context, "Receipt footer updated", Toast.LENGTH_SHORT).show()
                    },
                    singleLine = false
                )
                SettingsToggleRow(
                    label = "Auto-print Receipt",
                    checked = autoPrintReceipt,
                    onCheckedChange = {
                        autoPrintReceipt = it
                        viewModel.updateAutoPrintReceipt(it)
                        Toast.makeText(context, "Auto-print ${if (it) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // ─── 3. Inventory Alerts ──────────────────────────
            SettingsSectionCard(title = "Inventory Alerts") {
                SettingsTextField(
                    label = "Low Stock Threshold",
                    value = lowStockThreshold,
                    onValueChange = { input ->
                        val num = input.filter { it.isDigit() }.toIntOrNull() ?: return@SettingsTextField
                        if (num in 1..50) {
                            lowStockThreshold = num.toString()
                            viewModel.updateLowStockThreshold(num)
                            Toast.makeText(context, "Low stock threshold set to $num", Toast.LENGTH_SHORT).show()
                        }
                    },
                    keyboardType = KeyboardType.Number
                )
                Text(
                    text = "Alert when item stock falls below this number (1\u201350).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubdued
                )
            }

            // ─── 4. Notifications ─────────────────────────────
            SettingsSectionCard(title = "Notifications") {
                SettingsToggleRow(
                    label = "Sound Effects",
                    description = "Play sounds on actions",
                    checked = soundEnabled,
                    onCheckedChange = {
                        soundEnabled = it
                        viewModel.updateSoundEnabled(it)
                        Toast.makeText(context, "Sound effects ${if (it) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = BorderDefault, modifier = Modifier.padding(vertical = 4.dp))
                SettingsToggleRow(
                    label = "Low Stock Notifications",
                    description = "Notify when items are running low",
                    checked = notificationsEnabled,
                    onCheckedChange = {
                        notificationsEnabled = it
                        viewModel.updateNotificationsEnabled(it)
                        Toast.makeText(context, "Low stock notifications ${if (it) "enabled" else "disabled"}", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // ─── 5. Backup & Restore ──────────────────────────
            SettingsSectionCard(title = "Backup & Restore") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, "Not available on device", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDefault),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Text("Export Data")
                    }
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, "Not available on device", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDefault),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Text("Import Data")
                    }
                }
                Text(
                    text = "Export or import your store data as a file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubdued,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // ─── 6. About ─────────────────────────────────────
            SettingsSectionCard(title = "About", icon = Icons.Default.Info) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // App icon placeholder
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryGreen
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "SS",
                                style = MaterialTheme.typography.titleLarge,
                                color = Surface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Smart Sari-Sari POS",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Version 1.0.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubdued
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "A simple, easy-to-use point-of-sale application designed for small sari-sari stores in the Philippines. Manage your inventory, track sales, record credits (utang), and view reports \u2014 all in one app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubdued,
                    lineHeight = 18.sp
                )
            }

            // ─── 7. Danger Zone ───────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Danger Zone",
                        style = MaterialTheme.typography.titleMedium,
                        color = CriticalRed,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This action is irreversible. All items, transactions, and credits will be permanently deleted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSubdued,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showClearDataDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CriticalRed,
                            contentColor = Surface
                        )
                    ) {
                        Text("Clear All Data", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ─── Clear Data Confirmation Dialog ────────────────────────
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = {
                Text(
                    "Clear All Data?",
                    fontWeight = FontWeight.Bold,
                    color = CriticalRed
                )
            },
            text = {
                Text(
                    "This will permanently delete all items, transactions, credits, and inventory logs. " +
                            "This action cannot be undone.\n\nAre you sure you want to continue?",
                    color = TextSubdued,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllData()
                        showClearDataDialog = false
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                ) {
                    Text("Yes, Delete Everything", color = CriticalRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel", color = TextSubdued)
                }
            },
            containerColor = Surface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

// ─── Helper Composables ──────────────────────────────────────

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSubdued,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
            singleLine = singleLine,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = BorderDefault,
                cursorColor = PrimaryGreen,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubdued
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Surface,
                checkedTrackColor = PrimaryGreen,
                uncheckedThumbColor = Surface,
                uncheckedTrackColor = TextDisabled
            )
        )
    }
}
