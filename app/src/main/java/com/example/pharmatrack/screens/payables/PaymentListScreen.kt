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
import androidx.compose.ui.text.font.FontWeight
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
fun PaymentListScreen(
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPaymentDetail: (String) -> Unit,
    onNavigateToRecordPayment: () -> Unit
) {
    val payments by viewModel.filteredPayments.collectAsState()
    val paymentSummary by viewModel.paymentSummary.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val modeFilter by viewModel.paymentModeFilter.collectAsState()
    val statusFilter by viewModel.paymentStatusFilter.collectAsState()
    val searchQuery by viewModel.paymentSearchQuery.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAllPayments()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payments Made") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blue,
                    titleContentColor = Whitee
                ),
                actions = {
                    IconButton(onClick = { showFilterSheet = true }) {
                        Badge(
                            containerColor = if (modeFilter != null || statusFilter != null) Color.White else Color.Transparent
                        ) {
                            Icon(Icons.Default.FilterList, "Filter", tint = Whitee)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToRecordPayment,
                containerColor = Color(0xFF2E7D32),
                contentColor = Whitee
            ) {
                Icon(Icons.Default.Add, "Record Payment")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Whitee)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setPaymentSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search payments...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setPaymentSearchQuery("") }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status filters
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { viewModel.setPaymentStatusFilter(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Blue,
                            selectedLabelColor = Whitee
                        )
                    )
                }
                items(PaymentMadeStatus.values().toList()) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { viewModel.setPaymentStatusFilter(status) },
                        label = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = getPaymentStatusColor(status),
                            selectedLabelColor = Whitee
                        )
                    )
                }
            }

            // Payment Mode Filter Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    AssistChip(
                        onClick = { viewModel.setPaymentModeFilter(null) },
                        label = { Text("All Modes") },
                        leadingIcon = {
                            if (modeFilter == null) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
                items(PaymentMode.values().toList()) { mode ->
                    AssistChip(
                        onClick = { viewModel.setPaymentModeFilter(mode) },
                        label = { Text(mode.name.replace("_", " ")) },
                        leadingIcon = {
                            if (modeFilter == mode) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(getPaymentModeIcon(mode), null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
            }

            // Summary Card
            paymentSummary?.let { summary ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PaymentSummaryItem(
                            "Total",
                            summary.totalPayments.toString(),
                            Color(0xFF2E7D32)
                        )
                        PaymentSummaryItem(
                            "Pending",
                            summary.pendingPayments.toString(),
                            Color(0xFFEF6C00)
                        )
                        PaymentSummaryItem(
                            "Completed",
                            summary.completedPayments.toString(),
                            Color(0xFF1565C0)
                        )
                    }
                }
            }

            // Payments List
            if (isLoading && payments.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Blue)
                }
            } else if (payments.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotBlank() || modeFilter != null || statusFilter != null)
                                "No payments match your filters"
                            else
                                "No payments recorded",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                        if (searchQuery.isBlank() && modeFilter == null && statusFilter == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onNavigateToRecordPayment) {
                                Text("Record your first payment")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(payments, key = { it.id }) { payment ->
                        PaymentListCard(
                            payment = payment,
                            onClick = { onNavigateToPaymentDetail(payment.id) }
                        )
                    }
                }
            }
        }
    }

    // Filter Bottom Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Whitee
        ) {
            PaymentFilterSheet(
                currentModeFilter = modeFilter,
                currentStatusFilter = statusFilter,
                onModeSelect = {
                    viewModel.setPaymentModeFilter(it)
                },
                onStatusSelect = {
                    viewModel.setPaymentStatusFilter(it)
                },
                onClearFilters = {
                    viewModel.setPaymentModeFilter(null)
                    viewModel.setPaymentStatusFilter(null)
                    viewModel.setPaymentSearchQuery("")
                    showFilterSheet = false
                }
            )
        }
    }
}

@Composable
private fun PaymentSummaryItem(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )
    }
}

@Composable
private fun PaymentListCard(
    payment: PaymentMadeModel,
    onClick: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Payment Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(getPaymentStatusColor(payment.status).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    getPaymentModeIcon(payment.paymentMode),
                    contentDescription = null,
                    tint = getPaymentStatusColor(payment.status),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Payment Info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        payment.paymentNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    PaymentStatusChip(payment.status)
                }
                Text(
                    payment.vendorName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        dateFormat.format(Date(payment.paymentDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        payment.paymentMode.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Blue
                    )
                }
            }

            // Amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(payment.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
                if (payment.linkedBills.isNotEmpty()) {
                    Text(
                        "${payment.linkedBills.size} bill(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentStatusChip(status: PaymentMadeStatus) {
    val (color, text) = when (status) {
        PaymentMadeStatus.PENDING -> Color(0xFFEF6C00) to "Pending"
        PaymentMadeStatus.COMPLETED -> Color(0xFF2E7D32) to "Completed"
        PaymentMadeStatus.CANCELLED -> Color(0xFFC62828) to "Cancelled"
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
private fun PaymentFilterSheet(
    currentModeFilter: PaymentMode?,
    currentStatusFilter: PaymentMadeStatus?,
    onModeSelect: (PaymentMode?) -> Unit,
    onStatusSelect: (PaymentMadeStatus?) -> Unit,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            "Filter Payments",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Status filter
        Text(
            "By Status",
            style = MaterialTheme.typography.titleSmall,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))

        ListItem(
            headlineContent = { Text("All Statuses") },
            leadingContent = {
                RadioButton(
                    selected = currentStatusFilter == null,
                    onClick = { onStatusSelect(null) }
                )
            },
            modifier = Modifier.clickable { onStatusSelect(null) }
        )

        PaymentMadeStatus.values().forEach { status ->
            ListItem(
                headlineContent = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) },
                leadingContent = {
                    RadioButton(
                        selected = currentStatusFilter == status,
                        onClick = { onStatusSelect(status) },
                        colors = RadioButtonDefaults.colors(selectedColor = getPaymentStatusColor(status))
                    )
                },
                modifier = Modifier.clickable { onStatusSelect(status) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Mode filter
        Text(
            "By Payment Mode",
            style = MaterialTheme.typography.titleSmall,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))

        ListItem(
            headlineContent = { Text("All Modes") },
            leadingContent = {
                RadioButton(
                    selected = currentModeFilter == null,
                    onClick = { onModeSelect(null) }
                )
            },
            modifier = Modifier.clickable { onModeSelect(null) }
        )

        PaymentMode.values().forEach { mode ->
            ListItem(
                headlineContent = { Text(mode.name.replace("_", " ")) },
                leadingContent = {
                    RadioButton(
                        selected = currentModeFilter == mode,
                        onClick = { onModeSelect(mode) }
                    )
                },
                trailingContent = {
                    Icon(getPaymentModeIcon(mode), null, tint = Blue)
                },
                modifier = Modifier.clickable { onModeSelect(mode) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onClearFilters,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Clear All Filters")
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

private fun getPaymentStatusColor(status: PaymentMadeStatus): Color {
    return when (status) {
        PaymentMadeStatus.PENDING -> Color(0xFFEF6C00)
        PaymentMadeStatus.COMPLETED -> Color(0xFF2E7D32)
        PaymentMadeStatus.CANCELLED -> Color(0xFFC62828)
    }
}

private fun getPaymentModeIcon(mode: PaymentMode): androidx.compose.ui.graphics.vector.ImageVector {
    return when (mode) {
        PaymentMode.CASH -> Icons.Default.Money
        PaymentMode.BANK_TRANSFER -> Icons.Default.AccountBalance
        PaymentMode.CHEQUE -> Icons.Default.Description
        PaymentMode.UPI -> Icons.Default.PhoneAndroid
        PaymentMode.CREDIT_CARD -> Icons.Default.CreditCard
    }
}
