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
import com.smartsarisari.pos.data.entity.Item
import com.smartsarisari.pos.ui.theme.*
import com.smartsarisari.pos.ui.viewmodel.PosViewModel
import kotlinx.coroutines.launch

private val categories = listOf(
    "Staples", "Canned Goods", "Snacks", "Beverages",
    "Personal Care", "Condiments", "Household", "General"
)

private fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val navArguments = navBackStackEntry?.arguments
    val itemId = navArguments?.getString("itemId")?.toLongOrNull() ?: run {
        navController.navigate("inventory") { popUpTo("inventory") { inclusive = true } }
        return
    }

    var item by remember { mutableStateOf<Item?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(itemId) {
        item = viewModel.getItemById(itemId)
        isLoading = false
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = PrimaryGreen)
        }
        return
    }

    if (item == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Edit Item",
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
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Item not found",
                        color = TextSubdued,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { navController.navigate("inventory") { popUpTo("inventory") { inclusive = true } } }) {
                        Text("Go back to Inventory", color = PrimaryGreen, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        return
    }

    val currentItem = item!!

    var itemName by remember(itemId) { mutableStateOf(currentItem.name) }
    var priceText by remember(itemId) { mutableStateOf(currentItem.price.toString()) }
    var selectedCategory by remember(itemId) { mutableStateOf(currentItem.category) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Edit Item",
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
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

                            if (valid) {
                                viewModel.updateItem(
                                    itemId = itemId,
                                    name = itemName.trim(),
                                    price = price,
                                    category = selectedCategory
                                )
                                navController.navigate("inventory") {
                                    popUpTo("inventory") { inclusive = true }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Save Changes",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.deactivateItem(itemId)
                            navController.navigate("inventory") {
                                popUpTo("inventory") { inclusive = true }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(CriticalRed, CriticalRed)
                            )
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalRed)
                    ) {
                        Text(
                            text = "Deactivate Item",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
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
            // ── Status Chip ───────────────────────────────────────
            Row {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (currentItem.status == "ACTIVE") PrimaryGreenContainer else CriticalRedContainer
                ) {
                    Text(
                        text = if (currentItem.status == "ACTIVE") "● Active" else "● Inactive",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = if (currentItem.status == "ACTIVE") PrimaryGreen else CriticalRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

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
                    OutlinedTextField(
                        value = currentItem.barcode.ifEmpty { "No barcode" },
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        enabled = false,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = TextDisabled,
                            disabledBorderColor = BorderDefault,
                            disabledContainerColor = SurfaceSunken
                        ),
                        textStyle = TextStyle(fontSize = 14.sp, color = TextDisabled)
                    )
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

                    // Item Name (editable)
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

                    // Price (editable)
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
                                val parsed = it.toDoubleOrNull()
                                if (parsed != null && parsed > 0) priceError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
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

                    // Current Stock (disabled)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Current Stock",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedTextField(
                            value = currentItem.stock.toString(),
                            onValueChange = {},
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            enabled = false,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = TextDisabled,
                                disabledBorderColor = BorderDefault,
                                disabledContainerColor = SurfaceSunken
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, color = TextDisabled)
                        )
                        Text(
                            text = "Use Stock In from inventory to update stock",
                            color = TextSubdued,
                            fontSize = 12.sp
                        )
                    }

                    // Category Dropdown (editable)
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
