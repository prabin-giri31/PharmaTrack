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
fun PaymentDetailScreen(
    paymentId: String,
    viewModel: PayablesViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBill: (String) -> Unit
) {
    val payment by viewModel.selectedPayment.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var showMoreMenu by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LaunchedEffect(paymentId) {
        viewModel.loadPaymentById(paymentId)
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
                title = { Text(payment?.paymentNumber ?: "Payment Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2E7D32),
                    titleContentColor = Whitee
                ),
                actions = {
                    if (payment?.status == PaymentMadeStatus.PENDING) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, "More", tint = Whitee)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Confirm Payment") },
                                onClick = {
                                    showMoreMenu = false
                                    showConfirmDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF2E7D32)) }
                            )
                            DropdownMenuItem(
                                text = { Text("Cancel Payment", color = Color(0xFFC62828)) },
                                onClick = {
                                    showMoreMenu = false
                                    showCancelDialog = true
                                },
                                leadingIcon = { Icon(Icons.Default.Cancel, null, tint = Color(0xFFC62828)) }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading && payment == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF2E7D32))
            }
        } else if (payment == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Payment not found", color = Color.Gray)
            }
        } else {
            val currentPayment = payment!!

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
                    PaymentStatusBanner(currentPayment)
                }

                // Amount Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Payment Amount",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Whitee.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                currencyFormat.format(currentPayment.amount),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Whitee
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Whitee.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        getPaymentModeIcon(currentPayment.paymentMode),
                                        contentDescription = null,
                                        tint = Whitee,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        currentPayment.paymentMode.name.replace("_", " "),
                                        color = Whitee,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Payment Details Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Payment Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            DetailRow("Vendor", currentPayment.vendorName)
                            DetailRow(
                                "Payment Date",
                                dateFormat.format(Date(currentPayment.paymentDate))
                            )
                            DetailRow(
                                "Reference Number",
                                currentPayment.referenceNumber.ifBlank { "-" }
                            )
                            if (!currentPayment.notes.isNullOrBlank()) {
                                DetailRow("Notes", currentPayment.notes!!)
                            }
                            DetailRow("Created By", currentPayment.createdBy ?: "-")
                        }
                    }
                }

                // Linked Bills
                if (currentPayment.linkedBills.isNotEmpty()) {
                    item {
                        Text(
                            "Bills Paid",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(currentPayment.linkedBills) { allocation ->
                        BillAllocationCard(
                            allocation = allocation,
                            currencyFormat = currencyFormat,
                            onClick = { onNavigateToBill(allocation.billId) }
                        )
                    }
                }

                // Action Buttons
                if (currentPayment.status == PaymentMadeStatus.PENDING) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFC62828)
                                )
                            ) {
                                Icon(Icons.Default.Cancel, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel")
                            }
                            Button(
                                onClick = { showConfirmDialog = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2E7D32)
                                )
                            ) {
                                Icon(Icons.Default.CheckCircle, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Confirm")
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    // Confirm Payment Dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Payment?") },
            text = { Text("This will mark the payment as completed and update the linked bills.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.confirmPayment(paymentId) { _, _ -> }
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Cancel Payment Dialog
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Payment?") },
            text = { Text("This action cannot be undone. The payment will be marked as cancelled.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cancelPayment(paymentId) { _, _ -> }
                        showCancelDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) {
                    Text("Cancel Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun PaymentStatusBanner(payment: PaymentMadeModel) {
    val (color, icon, message) = when (payment.status) {
        PaymentMadeStatus.PENDING -> Triple(
            Color(0xFFEF6C00),
            Icons.Default.HourglassTop,
            "Payment is pending confirmation"
        )
        PaymentMadeStatus.COMPLETED -> Triple(
            Color(0xFF2E7D32),
            Icons.Default.CheckCircle,
            "Payment completed successfully"
        )
        PaymentMadeStatus.CANCELLED -> Triple(
            Color(0xFFC62828),
            Icons.Default.Cancel,
            "Payment has been cancelled"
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
                    payment.status.name.lowercase().replaceFirstChar { it.uppercase() },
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
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BillAllocationCard(
    allocation: BillAllocation,
    currencyFormat: NumberFormat,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        onClick = onClick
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
                    .background(Blue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Receipt,
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    allocation.billNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Bill Total: ${currencyFormat.format(allocation.billAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    currencyFormat.format(allocation.allocatedAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
                Text(
                    "Allocated",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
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
