package com.example.pharmatrack.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.*
import com.example.pharmatrack.viewModel.SalesViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class Sales : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Sales",
                    title = "Sales"
                ) {
                    SalesScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun SalesScreen(viewModel: SalesViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Orders", "Customers", "Invoices")

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    val salesSummary by viewModel.salesSummary.collectAsState()
    val customerSummary by viewModel.customerSummary.collectAsState()
    val invoiceSummary by viewModel.invoiceSummary.collectAsState()

    val orders by viewModel.filteredOrders.collectAsState()
    val customers by viewModel.filteredCustomers.collectAsState()
    val invoices by viewModel.filteredInvoices.collectAsState()

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { viewModel.loadAllData() }
    )

    // Snackbar host state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> context.startActivity(Intent(context, SalesOrderScreen::class.java))
                        1 -> context.startActivity(Intent(context, CustomerScreen::class.java))
                        2 -> context.startActivity(Intent(context, InvoiceScreen::class.java))
                    }
                },
                containerColor = Blue
            ) {
                Icon(Icons.Default.Add, "Add", tint = Color.White)
            }
        },
        containerColor = Gray
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = Blue
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pullRefresh(pullRefreshState)
            ) {
                when (selectedTab) {
                    0 -> OrdersTab(orders, salesSummary, viewModel)
                    1 -> CustomersTab(customers, customerSummary, viewModel)
                    2 -> InvoicesTab(invoices, invoiceSummary, viewModel)
                }

                PullRefreshIndicator(
                    refreshing = isLoading,
                    state = pullRefreshState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersTab(
    orders: List<SalesOrderModel>,
    summary: SalesSummary?,
    viewModel: SalesViewModel
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var showOrderDialog by remember { mutableStateOf(false) }
    val selectedOrder by viewModel.selectedOrder.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Cards
        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "Total Orders",
                        value = s.totalOrders.toString(),
                        icon = Icons.Default.ShoppingCart,
                        color = Blue,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Today",
                        value = s.todayOrders.toString(),
                        icon = Icons.Default.Today,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "Pending",
                        value = s.pendingOrders.toString(),
                        icon = Icons.Default.Pending,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Revenue",
                        value = formatCurrency(s.totalRevenue),
                        icon = Icons.Default.AttachMoney,
                        color = Color(0xFF9C27B0),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.setOrderSearchQuery(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search orders...") },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.setOrderSearchQuery("")
                        }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Status Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatusFilter == null,
                    onClick = {
                        selectedStatusFilter = null
                        viewModel.setOrderStatusFilter(null)
                    },
                    label = { Text("All") }
                )
                OrderStatus.entries.take(4).forEach { status ->
                    FilterChip(
                        selected = selectedStatusFilter == status,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == status) null else status
                            viewModel.setOrderStatusFilter(selectedStatusFilter)
                        },
                        label = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        // Orders List
        item {
            Text(
                "Recent Orders (${orders.size})",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }

        items(orders) { order ->
            OrderCard(
                order = order,
                onClick = {
                    viewModel.selectOrder(order)
                    showOrderDialog = true
                }
            )
        }

        if (orders.isEmpty()) {
            item {
                EmptyStateCard("No orders found", Icons.Default.ShoppingCart)
            }
        }
    }

    // Order Detail Dialog
    if (showOrderDialog && selectedOrder != null) {
        OrderDetailDialog(
            order = selectedOrder!!,
            onDismiss = {
                showOrderDialog = false
                viewModel.selectOrder(null)
            },
            onStatusChange = { status ->
                viewModel.updateOrderStatus(selectedOrder!!.orderId, status)
            },
            onShip = {
                viewModel.shipOrder(selectedOrder!!.orderId)
            }
        )
    }
}

@Composable
fun OrderCard(order: SalesOrderModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        order.customerName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "#${order.orderId.takeLast(6)}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                StatusChip(order.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Items: ${order.lineItems.size}", fontSize = 13.sp, color = Color.Gray)
                    Text(formatDate(order.createdAt), fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatCurrency(order.totalAmount),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Blue
                    )
                    PaymentStatusChip(order.paymentStatus)
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: OrderStatus) {
    val (color, bgColor) = when (status) {
        OrderStatus.PENDING -> Color(0xFFFF9800) to Color(0x20FF9800)
        OrderStatus.CONFIRMED -> Color(0xFF2196F3) to Color(0x202196F3)
        OrderStatus.PROCESSING -> Color(0xFF9C27B0) to Color(0x209C27B0)
        OrderStatus.SHIPPED -> Color(0xFF00BCD4) to Color(0x2000BCD4)
        OrderStatus.DELIVERED -> Color(0xFF4CAF50) to Color(0x204CAF50)
        OrderStatus.CANCELLED -> Color(0xFFF44336) to Color(0x20F44336)
        OrderStatus.RETURNED -> Color(0xFF795548) to Color(0x20795548)
    }
    Text(
        status.name,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
fun PaymentStatusChip(status: PaymentStatus) {
    val color = when (status) {
        PaymentStatus.PAID -> Color(0xFF4CAF50)
        PaymentStatus.UNPAID -> Color(0xFFF44336)
        PaymentStatus.PARTIAL -> Color(0xFFFF9800)
        PaymentStatus.REFUNDED -> Color(0xFF9E9E9E)
    }
    Text(
        status.name,
        fontSize = 10.sp,
        color = color
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersTab(
    customers: List<CustomerModel>,
    summary: CustomerSummary?,
    viewModel: SalesViewModel
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<CustomerType?>(null) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    val selectedCustomer by viewModel.selectedCustomer.collectAsState()
    val customerOrders by viewModel.customerOrders.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Cards
        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "Total",
                        value = s.totalCustomers.toString(),
                        icon = Icons.Default.People,
                        color = Blue,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Active",
                        value = s.activeCustomers.toString(),
                        icon = Icons.Default.CheckCircle,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "New",
                        value = s.newCustomersThisMonth.toString(),
                        icon = Icons.Default.PersonAdd,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Outstanding",
                        value = formatCurrency(s.totalOutstanding),
                        icon = Icons.Default.AccountBalance,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.setCustomerSearchQuery(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search customers...") },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.setCustomerSearchQuery("")
                        }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Type Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTypeFilter == null,
                    onClick = {
                        selectedTypeFilter = null
                        viewModel.setCustomerTypeFilter(null)
                    },
                    label = { Text("All") }
                )
                CustomerType.entries.take(4).forEach { type ->
                    FilterChip(
                        selected = selectedTypeFilter == type,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == type) null else type
                            viewModel.setCustomerTypeFilter(selectedTypeFilter)
                        },
                        label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        // Customers List
        item {
            Text(
                "Customers (${customers.size})",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }

        items(customers) { customer ->
            CustomerCard(
                customer = customer,
                onClick = {
                    viewModel.selectCustomer(customer)
                    showCustomerDialog = true
                }
            )
        }

        if (customers.isEmpty()) {
            item {
                EmptyStateCard("No customers found", Icons.Default.People)
            }
        }
    }

    // Customer Detail Dialog
    if (showCustomerDialog && selectedCustomer != null) {
        CustomerDetailDialog(
            customer = selectedCustomer!!,
            orders = customerOrders,
            onDismiss = {
                showCustomerDialog = false
                viewModel.selectCustomer(null)
            }
        )
    }
}

@Composable
fun CustomerCard(customer: CustomerModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    customer.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = Blue
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    customer.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    customer.phone,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.Gray
                    )
                    Text(
                        customer.city,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                CustomerTypeChip(customer.type)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${customer.orderCount} orders",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                if (customer.currentBalance > 0) {
                    Text(
                        "Due: ${formatCurrency(customer.currentBalance)}",
                        fontSize = 11.sp,
                        color = Color(0xFFF44336)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerTypeChip(type: CustomerType) {
    val (color, bgColor) = when (type) {
        CustomerType.PHARMACY -> Color(0xFF2196F3) to Color(0x202196F3)
        CustomerType.HOSPITAL -> Color(0xFFF44336) to Color(0x20F44336)
        CustomerType.CLINIC -> Color(0xFF4CAF50) to Color(0x204CAF50)
        CustomerType.RETAIL -> Color(0xFFFF9800) to Color(0x20FF9800)
        CustomerType.DISTRIBUTOR -> Color(0xFF9C27B0) to Color(0x209C27B0)
        CustomerType.WHOLESALE -> Color(0xFF00BCD4) to Color(0x2000BCD4)
    }
    Text(
        type.name,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesTab(
    invoices: List<InvoiceModel>,
    summary: InvoiceSummary?,
    viewModel: SalesViewModel
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<InvoiceStatus?>(null) }
    var showInvoiceDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    val selectedInvoice by viewModel.selectedInvoice.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Cards
        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "Total",
                        value = formatCurrency(s.totalAmount),
                        icon = Icons.Default.Receipt,
                        color = Blue,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Paid",
                        value = formatCurrency(s.paidAmount),
                        icon = Icons.Default.CheckCircle,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            summary?.let { s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "Pending",
                        value = formatCurrency(s.pendingAmount),
                        icon = Icons.Default.Pending,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Overdue",
                        value = "${s.overdueCount}",
                        icon = Icons.Default.Warning,
                        color = Color(0xFFF44336),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.setInvoiceSearchQuery(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search invoices...") },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.setInvoiceSearchQuery("")
                        }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Status Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatusFilter == null,
                    onClick = {
                        selectedStatusFilter = null
                        viewModel.setInvoiceStatusFilter(null)
                    },
                    label = { Text("All") }
                )
                listOf(InvoiceStatus.SENT, InvoiceStatus.PAID, InvoiceStatus.PARTIAL, InvoiceStatus.OVERDUE).forEach { status ->
                    FilterChip(
                        selected = selectedStatusFilter == status,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == status) null else status
                            viewModel.setInvoiceStatusFilter(selectedStatusFilter)
                        },
                        label = { Text(status.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        // Invoices List
        item {
            Text(
                "Invoices (${invoices.size})",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }

        items(invoices) { invoice ->
            InvoiceCard(
                invoice = invoice,
                onClick = {
                    viewModel.selectInvoice(invoice)
                    showInvoiceDialog = true
                }
            )
        }

        if (invoices.isEmpty()) {
            item {
                EmptyStateCard("No invoices found", Icons.Default.Receipt)
            }
        }
    }

    // Invoice Detail Dialog
    if (showInvoiceDialog && selectedInvoice != null) {
        InvoiceDetailDialog(
            invoice = selectedInvoice!!,
            onDismiss = {
                showInvoiceDialog = false
                viewModel.selectInvoice(null)
            },
            onRecordPayment = {
                showInvoiceDialog = false
                showPaymentDialog = true
            },
            onVoid = { reason ->
                viewModel.voidInvoice(selectedInvoice!!.invoiceId, reason)
            }
        )
    }

    // Payment Dialog
    if (showPaymentDialog && selectedInvoice != null) {
        RecordPaymentDialog(
            invoice = selectedInvoice!!,
            onDismiss = {
                showPaymentDialog = false
                viewModel.selectInvoice(null)
            },
            onConfirm = { payment ->
                viewModel.recordPayment(selectedInvoice!!.invoiceId, payment)
                showPaymentDialog = false
                viewModel.selectInvoice(null)
            }
        )
    }
}

@Composable
fun InvoiceCard(invoice: InvoiceModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        invoice.invoiceNumber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Blue
                    )
                    Text(
                        invoice.customerName,
                        fontSize = 14.sp
                    )
                }
                InvoiceStatusChip(invoice.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(formatDate(invoice.createdAt), fontSize = 12.sp, color = Color.Gray)
                    if (invoice.isOverdue) {
                        Text(
                            "OVERDUE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF44336)
                        )
                    } else {
                        Text(
                            "Due: ${formatDate(invoice.dueDate)}",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatCurrency(invoice.totalAmount),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (invoice.dueAmount > 0) {
                        Text(
                            "Due: ${formatCurrency(invoice.dueAmount)}",
                            fontSize = 12.sp,
                            color = Color(0xFFF44336)
                        )
                    } else {
                        Text(
                            "Paid",
                            fontSize = 12.sp,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceStatusChip(status: InvoiceStatus) {
    val (color, bgColor) = when (status) {
        InvoiceStatus.DRAFT -> Color.Gray to Color(0x20808080)
        InvoiceStatus.SENT -> Color(0xFF2196F3) to Color(0x202196F3)
        InvoiceStatus.VIEWED -> Color(0xFF00BCD4) to Color(0x2000BCD4)
        InvoiceStatus.PAID -> Color(0xFF4CAF50) to Color(0x204CAF50)
        InvoiceStatus.PARTIAL -> Color(0xFFFF9800) to Color(0x20FF9800)
        InvoiceStatus.OVERDUE -> Color(0xFFF44336) to Color(0x20F44336)
        InvoiceStatus.CANCELLED -> Color(0xFF795548) to Color(0x20795548)
        InvoiceStatus.VOID -> Color(0xFF9E9E9E) to Color(0x209E9E9E)
    }
    Text(
        status.name,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

// Shared Components
@Composable
fun SummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, fontSize = 11.sp, color = Color.Gray)
                Text(
                    value,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(message: String, icon: ImageVector) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = Color.Gray.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, color = Color.Gray)
        }
    }
}

// Dialogs
@Composable
fun OrderDetailDialog(
    order: SalesOrderModel,
    onDismiss: () -> Unit,
    onStatusChange: (OrderStatus) -> Unit,
    onShip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Order #${order.orderId.takeLast(6)}", fontWeight = FontWeight.Bold)
                StatusChip(order.status)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                DetailRow("Customer", order.customerName)
                DetailRow("Phone", order.customerPhone)
                DetailRow("Address", order.shippingAddress)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Items", fontWeight = FontWeight.SemiBold)
                order.lineItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.itemName} x${item.quantity}", fontSize = 13.sp)
                        Text(formatCurrency(item.total), fontSize = 13.sp)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow("Subtotal", formatCurrency(order.subtotal))
                DetailRow("Tax", formatCurrency(order.taxAmount))
                DetailRow("Discount", "-${formatCurrency(order.discountAmount)}")
                DetailRow("Total", formatCurrency(order.totalAmount), bold = true)
                DetailRow("Payment", order.paymentStatus.name)
            }
        },
        confirmButton = {
            if (order.status == OrderStatus.PROCESSING) {
                Button(
                    onClick = { onShip(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Ship Order")
                }
            } else if (order.status == OrderStatus.PENDING) {
                Button(
                    onClick = { onStatusChange(OrderStatus.CONFIRMED); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Confirm")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun CustomerDetailDialog(
    customer: CustomerModel,
    orders: List<SalesOrderModel>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Blue.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        customer.name.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = Blue
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(customer.name, fontWeight = FontWeight.Bold)
                    CustomerTypeChip(customer.type)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                DetailRow("Email", customer.email)
                DetailRow("Phone", customer.phone)
                DetailRow("City", customer.city)
                DetailRow("Address", customer.address)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow("Credit Limit", formatCurrency(customer.creditLimit))
                DetailRow("Balance Due", formatCurrency(customer.currentBalance))
                DetailRow("Lifetime Value", formatCurrency(customer.totalPurchases))
                DetailRow("Total Orders", customer.orderCount.toString())
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Recent Orders", fontWeight = FontWeight.SemiBold)
                if (orders.isEmpty()) {
                    Text("No orders yet", fontSize = 13.sp, color = Color.Gray)
                } else {
                    orders.take(3).forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("#${order.orderId.takeLast(6)}", fontSize = 13.sp)
                            Text(formatCurrency(order.totalAmount), fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun InvoiceDetailDialog(
    invoice: InvoiceModel,
    onDismiss: () -> Unit,
    onRecordPayment: () -> Unit,
    onVoid: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(invoice.invoiceNumber, fontWeight = FontWeight.Bold)
                InvoiceStatusChip(invoice.status)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                DetailRow("Customer", invoice.customerName)
                DetailRow("Address", invoice.customerAddress)
                DetailRow("Created", formatDate(invoice.createdAt))
                DetailRow("Due Date", formatDate(invoice.dueDate))
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Items", fontWeight = FontWeight.SemiBold)
                invoice.lineItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.itemName} x${item.quantity}", fontSize = 13.sp)
                        Text(formatCurrency(item.total), fontSize = 13.sp)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DetailRow("Subtotal", formatCurrency(invoice.subtotal))
                DetailRow("Tax", formatCurrency(invoice.taxAmount))
                DetailRow("Discount", "-${formatCurrency(invoice.discountAmount)}")
                DetailRow("Total", formatCurrency(invoice.totalAmount), bold = true)
                DetailRow("Paid", formatCurrency(invoice.paidAmount))
                DetailRow("Due", formatCurrency(invoice.dueAmount), bold = true)
                if (invoice.payments.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Payments", fontWeight = FontWeight.SemiBold)
                    invoice.payments.forEach { payment ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(payment.method, fontSize = 13.sp)
                            Text(formatCurrency(payment.amount), fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (invoice.status != InvoiceStatus.PAID && invoice.status != InvoiceStatus.VOID) {
                Button(
                    onClick = onRecordPayment,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Record Payment")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    invoice: InvoiceModel,
    onDismiss: () -> Unit,
    onConfirm: (PaymentRecord) -> Unit
) {
    var amount by remember { mutableStateOf(invoice.dueAmount.toString()) }
    var method by remember { mutableStateOf("Cash") }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Outstanding: ${formatCurrency(invoice.dueAmount)}", color = Color.Gray)

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = method,
                    onValueChange = { method = it },
                    label = { Text("Payment Method") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paymentAmount = amount.toDoubleOrNull() ?: 0.0
                    if (paymentAmount > 0) {
                        onConfirm(
                            PaymentRecord(
                                paymentId = "",
                                amount = paymentAmount,
                                method = method,
                                reference = reference,
                                notes = notes,
                                recordedBy = "Admin",
                                recordedAt = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 180.dp)
        )
    }
}

// Utility Functions
private fun formatCurrency(amount: Double): String {
    return "Rs. ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}
