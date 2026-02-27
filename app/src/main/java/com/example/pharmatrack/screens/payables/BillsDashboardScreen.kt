package com.example.pharmatrack.screens.payables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.PayablesViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsDashboardScreen(
    viewModel: PayablesViewModel,
    onNavigateToBillsList: () -> Unit,
    onNavigateToBillDetail: (String) -> Unit,
    onNavigateToCreateBill: () -> Unit,
    onNavigateToPayments: () -> Unit,
    onNavigateToCredits: () -> Unit
) {
    val dashboardData by viewModel.dashboardData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadDashboard()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bills & Payables") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blue,
                    titleContentColor = Whitee
                ),
                actions = {
                    IconButton(onClick = { viewModel.refreshDashboard() }) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = Whitee)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreateBill,
                containerColor = Blue,
                contentColor = Whitee
            ) {
                Icon(Icons.Default.Add, "Create Bill")
            }
        }
    ) { padding ->
        if (isLoading && dashboardData == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Blue)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Whitee),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Navigation
                item {
                    QuickActionsRow(
                        onBillsClick = onNavigateToBillsList,
                        onPaymentsClick = onNavigateToPayments,
                        onCreditsClick = onNavigateToCredits
                    )
                }

                // Summary Cards
                item {
                    dashboardData?.let { data ->
                        PayablesSummarySection(data.billSummary)
                    }
                }

                // Overdue Alert
                dashboardData?.overdueBills?.takeIf { it.isNotEmpty() }?.let { overdue ->
                    item {
                        OverdueAlertCard(
                            overdueBills = overdue,
                            totalAmount = overdue.sumOf { it.amountDue },
                            onViewAll = {
                                viewModel.setBillStatusFilter(BillStatus.OVERDUE)
                                onNavigateToBillsList()
                            },
                            onBillClick = onNavigateToBillDetail
                        )
                    }
                }

                // Upcoming Due Bills
                dashboardData?.upcomingDueBills?.takeIf { it.isNotEmpty() }?.let { upcoming ->
                    item {
                        UpcomingDueCard(
                            upcomingBills = upcoming,
                            onViewAll = onNavigateToBillsList,
                            onBillClick = onNavigateToBillDetail
                        )
                    }
                }

                // Recent Bills
                dashboardData?.recentBills?.takeIf { it.isNotEmpty() }?.let { bills ->
                    item {
                        Text(
                            "Recent Bills",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(bills.take(5)) { bill ->
                        BillQuickCard(
                            bill = bill,
                            onClick = { onNavigateToBillDetail(bill.id) }
                        )
                    }
                    item {
                        TextButton(
                            onClick = onNavigateToBillsList,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("View All Bills")
                            Icon(Icons.Default.ArrowForward, null, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }

                // Recent Payments
                dashboardData?.recentPayments?.takeIf { it.isNotEmpty() }?.let { payments ->
                    item {
                        Text(
                            "Recent Payments",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(payments.take(3)) { payment ->
                        PaymentQuickCard(
                            payment = payment,
                            onClick = onNavigateToPayments
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onBillsClick: () -> Unit,
    onPaymentsClick: () -> Unit,
    onCreditsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Receipt,
            title = "Bills",
            color = Blue,
            onClick = onBillsClick
        )
        QuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Payments,
            title = "Payments",
            color = Color(0xFF2E7D32),
            onClick = onPaymentsClick
        )
        QuickActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.CreditScore,
            title = "Credits",
            color = Color(0xFFE65100),
            onClick = onCreditsClick
        )
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}

@Composable
private fun PayablesSummarySection(summary: BillSummary) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Summary",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Total Payables Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Blue),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    "Total Outstanding Payables",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Whitee.copy(alpha = 0.8f)
                )
                Text(
                    currencyFormat.format(summary.totalPayables),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Whitee
                )
            }
        }

        // Status Cards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Overdue",
                count = summary.overdueBills,
                amount = summary.overdueAmount,
                color = Color(0xFFC62828)
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Due Soon",
                count = summary.openBills,
                amount = summary.upcomingDueAmount,
                color = Color(0xFFEF6C00)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Partial",
                count = summary.partialBills,
                amount = null,
                color = Color(0xFF1565C0)
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                label = "Paid",
                count = summary.paidBills,
                amount = summary.thisPeriodPayments,
                color = Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    amount: Double?,
    color: Color
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            if (amount != null) {
                Text(
                    currencyFormat.format(amount),
                    style = MaterialTheme.typography.bodySmall,
                    color = color.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun OverdueAlertCard(
    overdueBills: List<BillModel>,
    totalAmount: Double,
    onViewAll: () -> Unit,
    onBillClick: (String) -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Overdue Bills",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC62828)
                    )
                }
                Text(
                    currencyFormat.format(totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC62828)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            overdueBills.take(3).forEach { bill ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBillClick(bill.id) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            bill.billNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            bill.vendorName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                    Text(
                        currencyFormat.format(bill.amountDue),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFC62828)
                    )
                }
            }

            if (overdueBills.size > 3) {
                TextButton(onClick = onViewAll) {
                    Text("View all ${overdueBills.size} overdue bills")
                }
            }
        }
    }
}

@Composable
private fun UpcomingDueCard(
    upcomingBills: List<BillModel>,
    onViewAll: () -> Unit,
    onBillClick: (String) -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = Color(0xFFEF6C00),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Due in Next 7 Days",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEF6C00)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(upcomingBills.take(5)) { bill ->
                    Card(
                        modifier = Modifier
                            .width(160.dp)
                            .clickable { onBillClick(bill.id) },
                        colors = CardDefaults.cardColors(containerColor = Whitee)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                bill.billNumber,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                bill.vendorName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Due: ${dateFormat.format(Date(bill.dueDate))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFEF6C00)
                            )
                            Text(
                                currencyFormat.format(bill.amountDue),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillQuickCard(
    bill: BillModel,
    onClick: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        bill.billNumber,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BillStatusChip(bill.status)
                }
                Text(
                    bill.vendorName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Text(
                    "Due: ${dateFormat.format(Date(bill.dueDate))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bill.status == BillStatus.OVERDUE) Color(0xFFC62828) else Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(bill.amountDue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (bill.amountDue > 0) Blue else Color(0xFF2E7D32)
                )
                if (bill.paidAmount > 0 && bill.status != BillStatus.PAID) {
                    Text(
                        "Paid: ${currencyFormat.format(bill.paidAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }
    }
}

@Composable
fun BillStatusChip(status: BillStatus) {
    val (color, text) = when (status) {
        BillStatus.DRAFT -> Color(0xFF757575) to "Draft"
        BillStatus.OPEN -> Color(0xFF1565C0) to "Open"
        BillStatus.PARTIAL -> Color(0xFFEF6C00) to "Partial"
        BillStatus.PAID -> Color(0xFF2E7D32) to "Paid"
        BillStatus.OVERDUE -> Color(0xFFC62828) to "Overdue"
        BillStatus.VOID -> Color(0xFF424242) to "Void"
    }

    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PaymentQuickCard(
    payment: PaymentMadeModel,
    onClick: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2E7D32)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Payments,
                        contentDescription = null,
                        tint = Whitee,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        payment.paymentNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        payment.vendorName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Text(
                        dateFormat.format(Date(payment.paymentDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(payment.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
                Text(
                    payment.paymentMode.name.replace("_", " "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}
