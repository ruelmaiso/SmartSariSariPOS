package com.smartsarisari.pos.ui.screens.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarcodeReader
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.*
import com.smartsarisari.pos.ui.viewmodel.PosViewModel

private val categories = listOf(
    "Staples", "Canned Goods", "Snacks", "Beverages",
    "Personal Care", "Condiments", "Household", "General"
)

private fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    var barcode by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var stockText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("General") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var stockError by remember { mutableStateOf<String?>(null) }

    // Observe barcode scan result
    LaunchedEffect(Unit) {
        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.getStateFlow<String?>("scanned_barcode", null)
            ?.collect { scannedBarcode ->
                if (scannedBarcode != null) {
                    barcode = scannedBarcode
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.remove<String>("scanned_barcode")
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Add New Item",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigate("inventory") { popUpTo("inventory") { inclusive = true } } }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Surface,
                shadowElevation = 8.dp
            ) {
                Button(
                    onClick = {
                        // Validate
                        var valid = true
                        if (itemName.isBlank()) {
                            nameError = "Item name is required"
                            valid = false
                        } else {
                            nameError = null
                        }

                        val price = priceText.toDoubleOrNull()
                        if (price == null || price <= 0) {
                            priceError = "Enter a valid price greater than 0"
                            valid = false
                        } else {
                            priceError = null
                        }

                        val stock = stockText.toIntOrNull()
                        if (stock == null || stock < 0) {
                            stockError = "Enter a valid stock quantity (0 or more)"
                            valid = false
                        } else {
                            stockError = null
                        }

                        if (valid) {
                            viewModel.addItem(
                                name = itemName.trim(),
                                price = price,
                                stock = stock,
                                category = selectedCategory,
                                barcode = barcode.trim()
                            )
                            navController.navigate("inventory") {
                                popUpTo("inventory") { inclusive = true }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Save Item",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Barcode Card ──────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Barcode",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Leave empty to auto-generate",
                        color = TextSubdued,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    "Scan or enter barcode",
                                    color = TextDisabled,
                                    fontSize = 14.sp
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                unfocusedBorderColor = BorderDefault,
                                cursorColor = PrimaryGreen
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary)
                        )
                        OutlinedButton(
                            onClick = {
                                navController.navigate(Screen.BarcodeScanner.route)
                            },
                            modifier = Modifier.height(50.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(PrimaryGreen, PrimaryGreen)
                                )
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryGreen)
                        ) {
                            Icon(
                                Icons.Default.BarcodeReader,
                                contentDescription = "Scan",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scan", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // ── Product Info Card ─────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Product Info",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                    // Item Name
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Item Name *",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedTextField(
                            value = itemName,
                            onValueChange = {
                                itemName = it
                                if (it.isNotBlank()) nameError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("e.g. Lucky Me Pancit Canton", color = TextDisabled, fontSize = 14.sp)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            isError = nameError != null,
                            supportingText = nameError?.let { error ->
                                { Text(error, color = CriticalRed, fontSize = 12.sp) }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (nameError != null) CriticalRed else PrimaryGreen,
                                unfocusedBorderColor = if (nameError != null) CriticalRed else BorderDefault,
                                cursorColor = PrimaryGreen
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary)
                        )
                    }

                    // Price
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Price (₱) *",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = {
                                priceText = it
                                if (it.toDoubleOrNull() != null && it.toDoubleOrNull()!! > 0) priceError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("0.00", color = TextDisabled, fontSize = 14.sp)
                            },
                            prefix = {
                                Text("₱", color = TextSubdued, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            isError = priceError != null,
                            supportingText = priceError?.let { error ->
                                { Text(error, color = CriticalRed, fontSize = 12.sp) }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (priceError != null) CriticalRed else PrimaryGreen,
                                unfocusedBorderColor = if (priceError != null) CriticalRed else BorderDefault,
                                cursorColor = PrimaryGreen
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary)
                        )
                    }

                    // Stock Quantity
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Stock Quantity *",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = {
                                if (it.isEmpty() || it.all { ch -> ch.isDigit() }) {
                                    stockText = it
                                }
                                val parsed = it.toIntOrNull()
                                if (parsed != null && parsed >= 0) stockError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("0", color = TextDisabled, fontSize = 14.sp)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            isError = stockError != null,
                            supportingText = stockError?.let { error ->
                                { Text(error, color = CriticalRed, fontSize = 12.sp) }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (stockError != null) CriticalRed else PrimaryGreen,
                                unfocusedBorderColor = if (stockError != null) CriticalRed else BorderDefault,
                                cursorColor = PrimaryGreen
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary)
                        )
                    }

                    // Category Dropdown
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Category",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Box {
                            OutlinedTextField(
                                value = selectedCategory,
                                onValueChange = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { categoryDropdownExpanded = true },
                                readOnly = true,
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select category",
                                        tint = TextSubdued
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGreen,
                                    unfocusedBorderColor = BorderDefault,
                                    cursorColor = PrimaryGreen
                                ),
                                textStyle = TextStyle(fontSize = 14.sp, color = TextPrimary)
                            )
                            DropdownMenu(
                                expanded = categoryDropdownExpanded,
                                onDismissRequest = { categoryDropdownExpanded = false },
                                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                            ) {
                                categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                category,
                                                color = if (category == selectedCategory) PrimaryGreen else TextPrimary,
                                                fontWeight = if (category == selectedCategory) FontWeight.SemiBold else FontWeight.Normal,
                                                fontSize = 14.sp
                                            )
                                        },
                                        onClick = {
                                            selectedCategory = category
                                            categoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom spacer for sticky button area
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
