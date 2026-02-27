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
fun CreditDetailScreen(
    creditId: String,
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBill: (String) -> Unit,
    onApplyToBill: (String) -> Unit
) {
    val credit by viewModel.selectedCredit.collectAsState()
    val unpaidBills by viewModel.unpaidBills.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var showMoreMenu by remember { mutableStateOf(false) }
    var showVoidDialog by remember { mutableStateOf(false) }
    var showApplyDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LaunchedEffect(creditId) {
        viewModel.loadCreditById(creditId)
    }

    LaunchedEffect(credit) {
        credit?.let {
            viewModel.loadUnpaidBillsForVendor(it.vendorId)
        }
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
                title = { Text(credit?.creditNumber ?: "Credit Details") },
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
                    if (credit != null && credit!!.status in listOf(CreditStatus.OPEN, CreditStatus.PARTIAL)) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, "More", tint = Whitee)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Apply to Bill") },
                                onClick = {
                                    showMoreMenu = false
                                    showApplyDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.Receipt, null, tint = Blue) }
                            )
                            if (credit!!.appliedAmount == 0.0) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Void Credit", color = Color(0xFFC62828)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showVoidDialog = true
                                    },
                                    leadingIcon = { Icon(Icons.Default.Block, null, tint = Color(0xFFC62828)) }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading && credit == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFFE65100))
            }
        } else if (credit == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Credit not found", color = Color.Gray)
            }
        } else {
            val currentCredit = credit!!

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
                    CreditStatusBanner(currentCredit)
                }

                // Amount Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE65100)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "Total Credit",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Whitee.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        currencyFormat.format(currentCredit.totalAmount),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Whitee
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "Available",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Whitee.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        currencyFormat.format(currentCredit.balanceAmount),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (currentCredit.balanceAmount > 0) 
                                            Color(0xFFA5D6A7) else Whitee.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            if (currentCredit.appliedAmount > 0) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Applied: ${currencyFormat.format(currentCredit.appliedAmount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Whitee.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        "${((currentCredit.appliedAmount / currentCredit.totalAmount) * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Whitee
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (currentCredit.appliedAmount / currentCredit.totalAmount).toFloat() },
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

                // Credit Details
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Credit Information",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            DetailInfoRow("Vendor", currentCredit.vendorName)
                            DetailInfoRow(
                                "Credit Date",
                                dateFormat.format(Date(currentCredit.creditDate))
                            )
                            DetailInfoRow("Reason", null) {
                                CreditReasonChip(currentCredit.reason)
                            }
                            currentCredit.linkedReceiveNumber?.let {
                                DetailInfoRow("Linked Receipt", it, valueColor = Blue)
                            }
                            currentCredit.notes?.takeIf { it.isNotBlank() }?.let {
                                DetailInfoRow("Notes", it)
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
                                "Credit Items",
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

                items(currentCredit.lineItems) { item ->
                    CreditLineItemRow(item, currencyFormat)
                }

                // Application History
                if (currentCredit.applicationHistory.isNotEmpty()) {
                    item {
                        Text(
                            "Application History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(currentCredit.applicationHistory) { application ->
                        ApplicationHistoryCard(
                            application = application,
                            currencyFormat = currencyFormat,
                            dateFormat = dateFormat,
                            onBillClick = { onNavigateToBill(application.billId) }
                        )
                    }
                }

                // Action Button
                if (currentCredit.status in listOf(CreditStatus.OPEN, CreditStatus.PARTIAL)) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showApplyDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) {
                            Icon(Icons.Default.Receipt, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Apply to Bill")
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    // Void Dialog
    if (showVoidDialog) {
        AlertDialog(
            onDismissRequest = { showVoidDialog = false },
            title = { Text("Void Credit?") },
            text = { Text("This action cannot be undone. Are you sure you want to void this credit?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.voidCredit(creditId) { _, _ -> }
                        showVoidDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) {
                    Text("Void Credit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Apply to Bill Dialog
    if (showApplyDialog && credit != null) {
        ApplyToBillDialog(
            credit = credit!!,
            unpaidBills = unpaidBills,
            currencyFormat = currencyFormat,
            dateFormat = dateFormat,
            onDismiss = { showApplyDialog = false },
            onApply = { billId, billNumber, amount ->
                val application = CreditApplication(
                    billId = billId,
                    billNumber = billNumber,
                    appliedAmount = amount,
                    appliedDate = System.currentTimeMillis(),
                    appliedBy = "Admin"
                )
                viewModel.applyCredit(creditId, application) { success, _ ->
                    if (success) showApplyDialog = false
                }
            }
        )
    }
}

@Composable
private fun CreditStatusBanner(credit: VendorCreditModel) {
    val (color, icon, message) = when (credit.status) {
        CreditStatus.OPEN -> Triple(
            Color(0xFF1565C0),
            Icons.Default.CreditScore,
            "Credit is available for application"
        )
        CreditStatus.PARTIAL -> Triple(
            Color(0xFFEF6C00),
            Icons.Default.HourglassTop,
            "Partially applied to bills"
        )
        CreditStatus.APPLIED -> Triple(
            Color(0xFF2E7D32),
            Icons.Default.CheckCircle,
            "Credit fully applied"
        )
        CreditStatus.VOID -> Triple(
            Color(0xFF424242),
            Icons.Default.Block,
            "This credit has been voided"
        )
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
                    credit.status.name.lowercase().replaceFirstChar { it.uppercase() },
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
private fun DetailInfoRow(
    label: String,
    value: String?,
    valueColor: Color? = null,
    valueContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.Gray)
        if (valueContent != null) {
            valueContent()
        } else {
            Text(
                value ?: "",
                color = valueColor ?: Color.Unspecified,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CreditLineItemRow(
    item: CreditLineItem,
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
private fun ApplicationHistoryCard(
    application: CreditApplication,
    currencyFormat: NumberFormat,
    dateFormat: SimpleDateFormat,
    onBillClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        onClick = onBillClick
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
                    Icons.Default.Receipt,
                    contentDescription = null,
                    tint = Whitee,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    application.billNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    dateFormat.format(Date(application.appliedDate)),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(application.appliedAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
                Text(
                    "Applied",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApplyToBillDialog(
    credit: VendorCreditModel,
    unpaidBills: List<BillModel>,
    currencyFormat: NumberFormat,
    dateFormat: SimpleDateFormat,
    onDismiss: () -> Unit,
    onApply: (String, String, Double) -> Unit
) {
    var selectedBill by remember { mutableStateOf<BillModel?>(null) }
    var amount by remember { mutableStateOf(credit.balanceAmount.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apply Credit to Bill") },
        text = {
            Column {
                Text(
                    "Available: ${currencyFormat.format(credit.balanceAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE65100),
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (unpaidBills.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No unpaid bills for this vendor",
                                color = Color.Gray
                            )
                        }
                    }
                } else {
                    Text(
                        "Select Bill",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(unpaidBills) { bill ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedBill?.id == bill.id)
                                        Blue.copy(alpha = 0.1f) else Color(0xFFF5F5F5)
                                ),
                                onClick = { selectedBill = bill }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedBill?.id == bill.id,
                                        onClick = { selectedBill = bill }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            bill.billNumber,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "Due: ${dateFormat.format(Date(bill.dueDate))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    Text(
                                        currencyFormat.format(bill.amountDue),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount to Apply") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Text("Rs.") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedBill?.let { bill ->
                        amount.toDoubleOrNull()?.let { amt ->
                            onApply(bill.id, bill.billNumber, amt)
                        }
                    }
                },
                enabled = selectedBill != null &&
                          amount.toDoubleOrNull()?.let { 
                              it > 0 && it <= credit.balanceAmount 
                          } == true
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
