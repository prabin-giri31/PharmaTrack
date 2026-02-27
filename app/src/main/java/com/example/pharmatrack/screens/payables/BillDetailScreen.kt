package com.example.pharmatrack.screens.payables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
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
fun BillDetailScreen(
    billId: String,
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToRecordPayment: (String) -> Unit,
    onNavigateToEdit: (String) -> Unit
) {
    val bill by viewModel.selectedBill.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var showMoreMenu by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showVoidConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(billId) {
        viewModel.loadBillById(billId)
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Text(bill?.billNumber ?: "Bill Details")
                },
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
                    if (bill != null && bill!!.status !in listOf(BillStatus.PAID, BillStatus.VOID)) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, "More", tint = Whitee)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            if (bill!!.status == BillStatus.DRAFT) {
                                DropdownMenuItem(
                                    text = { Text("Edit Bill") },
                                    onClick = {
                                        showMoreMenu = false
                                        onNavigateToEdit(billId)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Record Payment") },
                                onClick = {
                                    showMoreMenu = false
                                    showPaymentDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.Payment, null) }
                            )
                            DropdownMenuItem(
                                text = { Text("Mark as Paid") },
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.markBillAsPaid(billId) { _, _ -> }
                                },
                                leadingIcon = { Icon(Icons.Default.CheckCircle, null) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Void Bill", color = Color(0xFFC62828)) },
                                onClick = {
                                    showMoreMenu = false
                                    showVoidConfirmDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.Block, null, tint = Color(0xFFC62828)) }
                            )
                            if (bill!!.status == BillStatus.DRAFT) {
                                DropdownMenuItem(
                                    text = { Text("Delete Bill", color = Color(0xFFC62828)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirmDialog = true
                                    },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFC62828)) }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading && bill == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Blue)
            }
        } else if (bill == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Bill not found", color = Color.Gray)
            }
        } else {
            val currentBill = bill!!
            val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
            val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Whitee),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Status Banner
                item {
                    BillStatusBanner(currentBill)
                }

                // Amount Summary Card
                item {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "Total Amount",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Whitee.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        currencyFormat.format(currentBill.totalAmount),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Whitee
                                    )
                                }
                                if (currentBill.paidAmount > 0) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Amount Due",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Whitee.copy(alpha = 0.8f)
                                        )
                                        Text(
                                            currencyFormat.format(currentBill.amountDue),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentBill.amountDue > 0) Color(0xFFFFCDD2) else Color(0xFFA5D6A7)
                                        )
                                    }
                                }
                            }

                            if (currentBill.paidAmount > 0 && currentBill.status != BillStatus.PAID) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Paid: ${currencyFormat.format(currentBill.paidAmount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Whitee.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        "${((currentBill.paidAmount / currentBill.totalAmount) * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Whitee
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (currentBill.paidAmount / currentBill.totalAmount).toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFA5D6A7),
                                    trackColor = Whitee.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }

                // Bill Info Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Bill Information",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            InfoRow("Vendor", currentBill.vendorName)
                            InfoRow("Bill Date", dateFormat.format(Date(currentBill.billDate)))
                            InfoRow(
                                "Due Date", 
                                dateFormat.format(Date(currentBill.dueDate)),
                                valueColor = if (currentBill.status == BillStatus.OVERDUE) Color(0xFFC62828) else null
                            )
                            
                            currentBill.linkedPONumber?.let {
                                InfoRow("Linked PO", it, valueColor = Blue)
                            }
                            
                            currentBill.notes?.takeIf { it.isNotBlank() }?.let {
                                InfoRow("Notes", it)
                            }
                        }
                    }
                }

                // Line Items
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Line Items",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Item",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    modifier = Modifier.weight(2f)
                                )
                                Text(
                                    "Qty",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Amount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }

                items(currentBill.lineItems) { item ->
                    LineItemRow(item, currencyFormat)
                }

                // Totals
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal", color = Color.Gray)
                                Text(currencyFormat.format(currentBill.subTotal))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tax (13%)", color = Color.Gray)
                                Text(currencyFormat.format(currentBill.tax))
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Total",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    currencyFormat.format(currentBill.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Payment History
                if (currentBill.paymentHistory.isNotEmpty()) {
                    item {
                        Text(
                            "Payment History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(currentBill.paymentHistory) { payment ->
                        PaymentHistoryCard(payment, currencyFormat, dateFormat)
                    }
                }

                // Action Buttons
                if (currentBill.status !in listOf(BillStatus.PAID, BillStatus.VOID)) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showPaymentDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) {
                            Icon(Icons.Default.Payment, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Record Payment")
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    // Quick Payment Dialog
    if (showPaymentDialog && bill != null) {
        QuickPaymentDialog(
            bill = bill!!,
            onDismiss = { showPaymentDialog = false },
            onRecordPayment = { amount, mode, reference ->
                val payment = BillPaymentRecord(
                    paymentId = UUID.randomUUID().toString(),
                    paymentDate = System.currentTimeMillis(),
                    amount = amount,
                    paymentMode = mode,
                    referenceNumber = reference
                )
                viewModel.recordBillPayment(billId, payment) { success, _ ->
                    if (success) showPaymentDialog = false
                }
            }
        )
    }

    // Void Confirmation Dialog
    if (showVoidConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showVoidConfirmDialog = false },
            title = { Text("Void Bill?") },
            text = { Text("This action cannot be undone. Are you sure you want to void this bill?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.voidBill(billId) { _, _ -> }
                        showVoidConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) {
                    Text("Void Bill")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Bill?") },
            text = { Text("This action cannot be undone. Are you sure you want to delete this bill?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBill(billId) { success, _ ->
                            if (success) onNavigateBack()
                        }
                        showDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BillStatusBanner(bill: BillModel) {
    val (color, icon, message) = when (bill.status) {
        BillStatus.DRAFT -> Triple(Color(0xFF757575), Icons.Default.Edit, "This bill is a draft")
        BillStatus.OPEN -> Triple(Color(0xFF1565C0), Icons.Default.Receipt, "Bill is open for payment")
        BillStatus.PARTIAL -> Triple(Color(0xFFEF6C00), Icons.Default.HourglassTop, "Partial payment received")
        BillStatus.PAID -> Triple(Color(0xFF2E7D32), Icons.Default.CheckCircle, "Bill paid in full")
        BillStatus.OVERDUE -> Triple(Color(0xFFC62828), Icons.Default.Warning, "Payment is overdue!")
        BillStatus.VOID -> Triple(Color(0xFF424242), Icons.Default.Block, "This bill has been voided")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    bill.status.name.replace("_", " "),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = color.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray)
        Text(
            value,
            color = valueColor ?: Color.Unspecified,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LineItemRow(
    item: BillLineItem,
    currencyFormat: NumberFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(2f)) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                "${item.quantity} ${item.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Text(
                currencyFormat.format(item.rate),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Text(
                currencyFormat.format(item.amount),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PaymentHistoryCard(
    payment: BillPaymentRecord,
    currencyFormat: NumberFormat,
    dateFormat: SimpleDateFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2E7D32)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Payment,
                    contentDescription = null,
                    tint = Whitee,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    currencyFormat.format(payment.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
                Text(
                    dateFormat.format(Date(payment.paymentDate)),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    payment.paymentMode.name.replace("_", " "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                if (payment.referenceNumber.isNotBlank()) {
                    Text(
                        payment.referenceNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickPaymentDialog(
    bill: BillModel,
    onDismiss: () -> Unit,
    onRecordPayment: (Double, PaymentMode, String) -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    
    var amount by remember { mutableStateOf(bill.amountDue.toString()) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var reference by remember { mutableStateOf("") }
    var showModeDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            Column {
                Text(
                    "Amount Due: ${currencyFormat.format(bill.amountDue)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Blue
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Text("Rs.") }
                )

                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = showModeDropdown,
                    onExpandedChange = { showModeDropdown = it }
                ) {
                    OutlinedTextField(
                        value = paymentMode.name.replace("_", " "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Mode") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModeDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = showModeDropdown,
                        onDismissRequest = { showModeDropdown = false }
                    ) {
                        PaymentMode.values().forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.name.replace("_", " ")) },
                                onClick = {
                                    paymentMode = mode
                                    showModeDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference Number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g., TXN123, Cheque No.") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paymentAmount = amount.toDoubleOrNull()
                    if (paymentAmount != null && paymentAmount > 0) {
                        onRecordPayment(paymentAmount, paymentMode, reference)
                    }
                },
                enabled = amount.toDoubleOrNull()?.let { it > 0 && it <= bill.amountDue } == true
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
