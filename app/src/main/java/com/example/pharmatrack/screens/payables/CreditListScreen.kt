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
fun CreditListScreen(
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCreditDetail: (String) -> Unit,
    onNavigateToCreateCredit: () -> Unit
) {
    val credits by viewModel.filteredCredits.collectAsState()
    val creditSummary by viewModel.creditSummary.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val statusFilter by viewModel.creditStatusFilter.collectAsState()
    val reasonFilter by viewModel.creditReasonFilter.collectAsState()
    val searchQuery by viewModel.creditSearchQuery.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAllCredits()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vendor Credits") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFE65100),
                    titleContentColor = Whitee
                ),
                actions = {
                    IconButton(onClick = { showFilterSheet = true }) {
                        Badge(
                            containerColor = if (statusFilter != null || reasonFilter != null) Color.White else Color.Transparent
                        ) {
                            Icon(Icons.Default.FilterList, "Filter", tint = Whitee)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreateCredit,
                containerColor = Color(0xFFE65100),
                contentColor = Whitee
            ) {
                Icon(Icons.Default.Add, "Create Credit")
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
                onValueChange = { viewModel.setCreditSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search credits...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setCreditSearchQuery("") }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Status Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { viewModel.setCreditStatusFilter(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE65100),
                            selectedLabelColor = Whitee
                        )
                    )
                }
                items(CreditStatus.values().filter { it != CreditStatus.VOID }) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { viewModel.setCreditStatusFilter(status) },
                        label = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = getCreditStatusColor(status),
                            selectedLabelColor = Whitee
                        )
                    )
                }
            }

            // Reason Filter Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    AssistChip(
                        onClick = { viewModel.setCreditReasonFilter(null) },
                        label = { Text("All Reasons") },
                        leadingIcon = {
                            if (reasonFilter == null) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
                items(CreditReason.values().toList()) { reason ->
                    AssistChip(
                        onClick = { viewModel.setCreditReasonFilter(reason) },
                        label = { Text(reason.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        leadingIcon = {
                            if (reasonFilter == reason) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }
            }

            // Summary Card
            creditSummary?.let { summary ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CreditSummaryItem(
                                "Total",
                                summary.totalCredits.toString(),
                                Color(0xFFE65100)
                            )
                            CreditSummaryItem(
                                "Open",
                                summary.openCredits.toString(),
                                Color(0xFF1565C0)
                            )
                            CreditSummaryItem(
                                "Partial",
                                summary.partialCredits.toString(),
                                Color(0xFFEF6C00)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Available Balance", color = Color.Gray)
                            Text(
                                NumberFormat.getCurrencyInstance(Locale("en", "NP"))
                                    .format(summary.availableBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                    }
                }
            }

            // Credits List
            if (isLoading && credits.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFE65100))
                }
            } else if (credits.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CreditScore,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotBlank() || statusFilter != null || reasonFilter != null)
                                "No credits match your filters"
                            else
                                "No vendor credits",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                        if (searchQuery.isBlank() && statusFilter == null && reasonFilter == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onNavigateToCreateCredit) {
                                Text("Create your first credit note")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(credits, key = { it.id }) { credit ->
                        CreditListCard(
                            credit = credit,
                            onClick = { onNavigateToCreditDetail(credit.id) }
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
            CreditFilterSheet(
                currentStatusFilter = statusFilter,
                currentReasonFilter = reasonFilter,
                onStatusSelect = { viewModel.setCreditStatusFilter(it) },
                onReasonSelect = { viewModel.setCreditReasonFilter(it) },
                onClearFilters = {
                    viewModel.setCreditStatusFilter(null)
                    viewModel.setCreditReasonFilter(null)
                    viewModel.setCreditSearchQuery("")
                    showFilterSheet = false
                }
            )
        }
    }
}

@Composable
private fun CreditSummaryItem(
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
private fun CreditListCard(
    credit: VendorCreditModel,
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
            // Credit Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(getCreditStatusColor(credit.status).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.CreditScore,
                    contentDescription = null,
                    tint = getCreditStatusColor(credit.status),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Credit Info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        credit.creditNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CreditStatusChip(credit.status)
                }
                Text(
                    credit.vendorName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreditReasonChip(credit.reason)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        dateFormat.format(Date(credit.creditDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            // Amounts
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(credit.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (credit.balanceAmount > 0 && credit.status != CreditStatus.APPLIED) {
                    Text(
                        "Available: ${currencyFormat.format(credit.balanceAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2E7D32)
                    )
                }
                if (credit.appliedAmount > 0) {
                    Text(
                        "Applied: ${currencyFormat.format(credit.appliedAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun CreditStatusChip(status: CreditStatus) {
    val (color, text) = when (status) {
        CreditStatus.OPEN -> Color(0xFF1565C0) to "Open"
        CreditStatus.PARTIAL -> Color(0xFFEF6C00) to "Partial"
        CreditStatus.APPLIED -> Color(0xFF2E7D32) to "Applied"
        CreditStatus.VOID -> Color(0xFF424242) to "Void"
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
fun CreditReasonChip(reason: CreditReason) {
    val (color, icon) = when (reason) {
        CreditReason.RETURN -> Color(0xFF7B1FA2) to Icons.Default.Undo
        CreditReason.DAMAGED -> Color(0xFFC62828) to Icons.Default.BrokenImage
        CreditReason.OVERCHARGE -> Color(0xFF1565C0) to Icons.Default.PriceChange
        CreditReason.DISCOUNT -> Color(0xFF2E7D32) to Icons.Default.LocalOffer
        CreditReason.OTHER -> Color(0xFF757575) to Icons.Default.MoreHoriz
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                reason.name.lowercase().replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun CreditFilterSheet(
    currentStatusFilter: CreditStatus?,
    currentReasonFilter: CreditReason?,
    onStatusSelect: (CreditStatus?) -> Unit,
    onReasonSelect: (CreditReason?) -> Unit,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            "Filter Credits",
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

        CreditStatus.values().filter { it != CreditStatus.VOID }.forEach { status ->
            ListItem(
                headlineContent = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) },
                leadingContent = {
                    RadioButton(
                        selected = currentStatusFilter == status,
                        onClick = { onStatusSelect(status) },
                        colors = RadioButtonDefaults.colors(selectedColor = getCreditStatusColor(status))
                    )
                },
                modifier = Modifier.clickable { onStatusSelect(status) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Reason filter
        Text(
            "By Reason",
            style = MaterialTheme.typography.titleSmall,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))

        ListItem(
            headlineContent = { Text("All Reasons") },
            leadingContent = {
                RadioButton(
                    selected = currentReasonFilter == null,
                    onClick = { onReasonSelect(null) }
                )
            },
            modifier = Modifier.clickable { onReasonSelect(null) }
        )

        CreditReason.values().forEach { reason ->
            ListItem(
                headlineContent = { Text(reason.name.lowercase().replaceFirstChar { it.uppercase() }) },
                leadingContent = {
                    RadioButton(
                        selected = currentReasonFilter == reason,
                        onClick = { onReasonSelect(reason) }
                    )
                },
                modifier = Modifier.clickable { onReasonSelect(reason) }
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

private fun getCreditStatusColor(status: CreditStatus): Color {
    return when (status) {
        CreditStatus.OPEN -> Color(0xFF1565C0)
        CreditStatus.PARTIAL -> Color(0xFFEF6C00)
        CreditStatus.APPLIED -> Color(0xFF2E7D32)
        CreditStatus.VOID -> Color(0xFF424242)
    }
}
