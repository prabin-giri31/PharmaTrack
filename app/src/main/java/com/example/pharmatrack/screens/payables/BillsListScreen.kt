package com.example.pharmatrack.screens.payables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pharmatrack.model.BillModel
import com.example.pharmatrack.model.BillStatus
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.PayablesViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsListScreen(
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBillDetail: (String) -> Unit,
    onNavigateToCreateBill: () -> Unit
) {
    val bills by viewModel.filteredBills.collectAsState()
    val billSummary by viewModel.billSummary.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentFilter by viewModel.billStatusFilter.collectAsState()
    val searchQuery by viewModel.billSearchQuery.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAllBills()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bills") },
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
                            containerColor = if (currentFilter != null) Color.White else Color.Transparent
                        ) {
                            Icon(Icons.Default.FilterList, "Filter", tint = Whitee)
                        }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Whitee)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setBillSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search bills...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setBillSearchQuery("") }) {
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
                        selected = currentFilter == null,
                        onClick = { viewModel.setBillStatusFilter(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Blue,
                            selectedLabelColor = Whitee
                        )
                    )
                }
                items(BillStatus.values().filter { it != BillStatus.VOID }) { status ->
                    FilterChip(
                        selected = currentFilter == status,
                        onClick = { viewModel.setBillStatusFilter(status) },
                        label = { Text(status.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = getStatusColor(status),
                            selectedLabelColor = Whitee
                        )
                    )
                }
            }

            // Summary Row
            billSummary?.let { summary ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryItem("Total", summary.totalBills.toString())
                        SummaryItem("Open", summary.openBills.toString())
                        SummaryItem("Overdue", summary.overdueBills.toString(), Color(0xFFC62828))
                        SummaryItem("Partial", summary.partialBills.toString())
                    }
                }
            }

            // Bills List
            if (isLoading && bills.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Blue)
                }
            } else if (bills.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Receipt,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (searchQuery.isNotBlank() || currentFilter != null)
                                "No bills match your filters"
                            else
                                "No bills found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                        if (searchQuery.isBlank() && currentFilter == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onNavigateToCreateBill) {
                                Text("Create your first bill")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bills, key = { it.id }) { bill ->
                        BillListCard(
                            bill = bill,
                            onClick = { onNavigateToBillDetail(bill.id) }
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
            BillFilterSheet(
                currentFilter = currentFilter,
                onFilterSelect = {
                    viewModel.setBillStatusFilter(it)
                    showFilterSheet = false
                },
                onClearFilters = {
                    viewModel.setBillStatusFilter(null)
                    viewModel.setBillSearchQuery("")
                    showFilterSheet = false
                }
            )
        }
    }
}

@Composable
private fun SummaryItem(
    label: String,
    value: String,
    color: Color = Color.Unspecified
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color.takeIf { it != Color.Unspecified } ?: Blue
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )
    }
}

@Composable
private fun BillListCard(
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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            bill.billNumber,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BillStatusChip(bill.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        bill.vendorName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        currencyFormat.format(bill.totalAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (bill.paidAmount > 0 && bill.status != BillStatus.PAID) {
                        Text(
                            "Due: ${currencyFormat.format(bill.amountDue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (bill.status == BillStatus.OVERDUE) Color(0xFFC62828) else Color(0xFFEF6C00)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Info Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Bill: ${dateFormat.format(Date(bill.billDate))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Event,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (bill.status == BillStatus.OVERDUE) Color(0xFFC62828) else Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Due: ${dateFormat.format(Date(bill.dueDate))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bill.status == BillStatus.OVERDUE) Color(0xFFC62828) else Color.Gray
                    )
                }
            }

            // PO Reference if exists
            bill.linkedPONumber?.let { poNum ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Link,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Blue
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Linked PO: $poNum",
                        style = MaterialTheme.typography.bodySmall,
                        color = Blue
                    )
                }
            }

            // Payment Progress if partial
            if (bill.paidAmount > 0 && bill.status != BillStatus.PAID) {
                Spacer(modifier = Modifier.height(12.dp))
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Payment Progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                        Text(
                            "${((bill.paidAmount / bill.totalAmount) * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF2E7D32)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (bill.paidAmount / bill.totalAmount).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Color(0xFF2E7D32),
                        trackColor = Color.LightGray.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BillFilterSheet(
    currentFilter: BillStatus?,
    onFilterSelect: (BillStatus?) -> Unit,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            "Filter Bills",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "By Status",
            style = MaterialTheme.typography.titleSmall,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(8.dp))

        // All option
        ListItem(
            headlineContent = { Text("All Bills") },
            leadingContent = {
                RadioButton(
                    selected = currentFilter == null,
                    onClick = { onFilterSelect(null) }
                )
            },
            modifier = Modifier.clickable { onFilterSelect(null) }
        )

        BillStatus.values().filter { it != BillStatus.VOID }.forEach { status ->
            ListItem(
                headlineContent = { 
                    Text(status.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() })
                },
                leadingContent = {
                    RadioButton(
                        selected = currentFilter == status,
                        onClick = { onFilterSelect(status) },
                        colors = RadioButtonDefaults.colors(selectedColor = getStatusColor(status))
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(getStatusColor(status), RoundedCornerShape(2.dp))
                    )
                },
                modifier = Modifier.clickable { onFilterSelect(status) }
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

private fun getStatusColor(status: BillStatus): Color {
    return when (status) {
        BillStatus.DRAFT -> Color(0xFF757575)
        BillStatus.OPEN -> Color(0xFF1565C0)
        BillStatus.PARTIAL -> Color(0xFFEF6C00)
        BillStatus.PAID -> Color(0xFF2E7D32)
        BillStatus.OVERDUE -> Color(0xFFC62828)
        BillStatus.VOID -> Color(0xFF424242)
    }
}
