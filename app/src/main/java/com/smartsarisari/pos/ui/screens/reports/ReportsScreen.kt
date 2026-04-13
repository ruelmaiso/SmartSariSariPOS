package com.smartsarisari.pos.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.smartsarisari.pos.data.repository.DailyIncome
import com.smartsarisari.pos.data.repository.TopSeller
import com.smartsarisari.pos.ui.navigation.Screen
import com.smartsarisari.pos.ui.theme.*
import com.smartsarisari.pos.ui.viewmodel.PosViewModel

private fun formatPeso(amount: Double): String = "₱%,.2f".format(amount)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    navController: NavController,
    viewModel: PosViewModel = viewModel()
) {
    val todayIncome by viewModel.todayIncome.collectAsState()
    val weeklyIncome by viewModel.weeklyIncome.collectAsState()
    val monthlyIncome by viewModel.monthlyIncome.collectAsState()
    val yearlyIncome by viewModel.yearlyIncome.collectAsState()
    val topSellers by viewModel.topSellers.collectAsState()
    val dailyChart by viewModel.dailyChart.collectAsState()
    val outOfStockItems by viewModel.outOfStockItems.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshReportsData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ─── Income Breakdown Card ────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Income Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IncomePeriodItem(
                            label = "Today",
                            amount = todayIncome.amount,
                            isToday = true,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider()
                        IncomePeriodItem(
                            label = "This Week",
                            amount = weeklyIncome,
                            isToday = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IncomePeriodItem(
                            label = "This Month",
                            amount = monthlyIncome,
                            isToday = false,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider()
                        IncomePeriodItem(
                            label = "This Year",
                            amount = yearlyIncome,
                            isToday = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ─── Daily Income (7 Days) Bar Chart ──────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Daily Income (7 Days)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    DailyIncomeChart(
                        dailyData = dailyChart
                    )
                }
            }

            // ─── Top 5 Sellers ────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Top 5 Sellers",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (topSellers.isEmpty()) {
                        Text(
                            text = "No sales data yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSubdued,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        topSellers.forEachIndexed { index, seller ->
                            TopSellerItem(
                                rank = index + 1,
                                seller = seller
                            )
                            if (index < topSellers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = BorderDefault
                                )
                            }
                        }
                    }
                }
            }

            // ─── Out of Stock ─────────────────────────────────
            if (outOfStockItems.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Out of Stock",
                            style = MaterialTheme.typography.titleMedium,
                            color = CriticalRed,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        outOfStockItems.forEach { item ->
                            OutOfStockItem(itemName = item.name)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ─── Helper Composables ──────────────────────────────────────

@Composable
private fun IncomePeriodItem(
    label: String,
    amount: Double,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSubdued
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatPeso(amount),
            style = MaterialTheme.typography.titleSmall,
            color = if (isToday) PrimaryGreen else TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(40.dp)
            .background(BorderDefault)
    )
}

@Composable
private fun DailyIncomeChart(
    dailyData: List<DailyIncome>
) {
    if (dailyData.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No data for the past 7 days",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSubdued
            )
        }
        return
    }

    val maxAmount = dailyData.maxOfOrNull { it.amount } ?: 0.0
    val todayIndex = dailyData.lastIndex

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        dailyData.forEachIndexed { index, daily ->
            val barHeightFraction = if (maxAmount > 0) daily.amount / maxAmount else 0f
            val isToday = index == todayIndex

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(180.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                // Amount label on top
                Text(
                    text = if (daily.amount > 0) formatPeso(daily.amount) else "₱0",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) PrimaryGreen else TextSubdued,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Bar
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .fillMaxHeight(barHeightFraction.coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (isToday) PrimaryGreen
                            else PrimaryGreenContainer
                        )
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Day label below
                Text(
                    text = daily.day,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) PrimaryGreen else TextSubdued,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun TopSellerItem(
    rank: Int,
    seller: TopSeller
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank circle
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = if (rank == 1) PrimaryGreen else TextDisabled.copy(alpha = 0.3f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelSmall,
                color = if (rank == 1) Surface else TextSubdued,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Item name
        Text(
            text = seller.item.name,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Total sold
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrimaryGreenContainer
        ) {
            Text(
                text = "${seller.totalSold} sold",
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryGreen,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun OutOfStockItem(
    itemName: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = itemName,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CriticalRedContainer
        ) {
            Text(
                text = "0 stock",
                style = MaterialTheme.typography.labelSmall,
                color = CriticalRed,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
