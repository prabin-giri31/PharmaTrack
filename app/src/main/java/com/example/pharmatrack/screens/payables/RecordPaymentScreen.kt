package com.example.pharmatrack.screens.payables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.PayablesViewModel
import com.example.pharmatrack.viewModel.PurchaseViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentScreen(
    viewModel: PayablesViewModel,
    purchaseViewModel: PurchaseViewModel,
    onNavigateBack: () -> Unit
) {
    val vendors by purchaseViewModel.vendors.collectAsState()
    val unpaidBills by viewModel.unpaidBills.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    // Form State
    var selectedVendor by remember { mutableStateOf<VendorModel?>(null) }
    var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var referenceNumber by remember { mutableStateOf("") }
    var totalAmount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedBills by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }

    var showVendorDropdown by remember { mutableStateOf(false) }
    var showModeDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showBillSelector by remember { mutableStateOf(false) }

    // Calculate totals
    val allocatedAmount = selectedBills.values.sum()
    val totalPayment = totalAmount.toDoubleOrNull() ?: 0.0
    val unallocatedAmount = totalPayment - allocatedAmount

    LaunchedEffect(Unit) {
        purchaseViewModel.loadVendors()
    }

    LaunchedEffect(selectedVendor) {
        selectedVendor?.let {
            viewModel.loadUnpaidBillsForVendor(it.vendorId)
            selectedBills = emptyMap()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Record Payment") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, "Cancel", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2E7D32),
                    titleContentColor = Whitee
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Whitee),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vendor Selection
            item {
                Text(
                    "Payment Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = showVendorDropdown,
                    onExpandedChange = { showVendorDropdown = it }
                ) {
                    OutlinedTextField(
                        value = selectedVendor?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Vendor *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showVendorDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        isError = selectedVendor == null,
                        leadingIcon = { Icon(Icons.Default.Business, null) }
                    )
                    ExposedDropdownMenu(
                        expanded = showVendorDropdown,
                        onDismissRequest = { showVendorDropdown = false }
                    ) {
                        vendors.forEach { vendor ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(vendor.name)
                                        Text(
                                            vendor.contactPerson,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                },
                                onClick = {
                                    selectedVendor = vendor
                                    showVendorDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // Payment Date and Mode
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = dateFormat.format(Date(paymentDate)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Date") },
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.CalendarToday, null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    ExposedDropdownMenuBox(
                        expanded = showModeDropdown,
                        onExpandedChange = { showModeDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = paymentMode.name.replace("_", " "),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mode") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModeDropdown) },
                            modifier = Modifier.menuAnchor()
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
                                    },
                                    leadingIcon = {
                                        Icon(
                                            when (mode) {
                                                PaymentMode.CASH -> Icons.Default.Money
                                                PaymentMode.BANK_TRANSFER -> Icons.Default.AccountBalance
                                                PaymentMode.CHEQUE -> Icons.Default.Description
                                                PaymentMode.UPI -> Icons.Default.PhoneAndroid
                                                PaymentMode.CREDIT_CARD -> Icons.Default.CreditCard
                                            },
                                            null
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Amount and Reference
            item {
                OutlinedTextField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it },
                    label = { Text("Payment Amount *") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    leadingIcon = { Text("Rs.") },
                    isError = totalAmount.toDoubleOrNull() == null || (totalAmount.toDoubleOrNull() ?: 0.0) <= 0
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = referenceNumber,
                    onValueChange = { referenceNumber = it },
                    label = { Text("Reference Number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g., Transaction ID, Cheque No.") }
                )
            }

            // Bill Selection
            if (selectedVendor != null && unpaidBills.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Allocate to Bills",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showBillSelector = true }) {
                            Icon(Icons.Default.Add, null)
                            Text("Select Bills")
                        }
                    }
                }

                if (selectedBills.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showBillSelector = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.Receipt,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Select bills to allocate payment",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                } else {
                    items(selectedBills.keys.toList()) { billId ->
                        val bill = unpaidBills.find { it.id == billId }
                        if (bill != null) {
                            SelectedBillCard(
                                bill = bill,
                                allocatedAmount = selectedBills[billId] ?: 0.0,
                                currencyFormat = currencyFormat,
                                dateFormat = dateFormat,
                                onAmountChange = { newAmount ->
                                    selectedBills = selectedBills.toMutableMap().apply {
                                        put(billId, newAmount)
                                    }
                                },
                                onRemove = {
                                    selectedBills = selectedBills.toMutableMap().apply {
                                        remove(billId)
                                    }
                                }
                            )
                        }
                    }

                    // Allocation Summary
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (unallocatedAmount < 0) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total Payment")
                                    Text(
                                        currencyFormat.format(totalPayment),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Allocated")
                                    Text(currencyFormat.format(allocatedAmount))
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        if (unallocatedAmount >= 0) "Unallocated" else "Over-allocated",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        currencyFormat.format(kotlin.math.abs(unallocatedAmount)),
                                        fontWeight = FontWeight.Bold,
                                        color = if (unallocatedAmount < 0) Color(0xFFC62828) else Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notes
            item {
                Text(
                    "Additional Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add notes...") },
                    minLines = 2,
                    maxLines = 4
                )
            }

            // Submit Button
            item {
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (selectedVendor != null && totalPayment > 0 && unallocatedAmount >= 0) {
                            val allocations = selectedBills.map { (billId, amount) ->
                                val bill = unpaidBills.find { it.id == billId }
                                BillAllocation(
                                    billId = billId,
                                    billNumber = bill?.billNumber ?: "",
                                    billAmount = bill?.totalAmount ?: 0.0,
                                    allocatedAmount = amount
                                )
                            }

                            val payment = PaymentMadeModel(
                                id = UUID.randomUUID().toString(),
                                paymentNumber = viewModel.generatePaymentNumber(),
                                vendorId = selectedVendor!!.vendorId,
                                vendorName = selectedVendor!!.name,
                                paymentDate = paymentDate,
                                paymentMode = paymentMode,
                                referenceNumber = referenceNumber,
                                amount = totalPayment,
                                linkedBills = allocations,
                                notes = notes,
                                status = PaymentMadeStatus.PENDING,
                                createdBy = "Admin"
                            )

                            viewModel.createPayment(payment) { success, _ ->
                                if (success) {
                                    onNavigateBack()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedVendor != null &&
                              totalPayment > 0 &&
                              unallocatedAmount >= 0 &&
                              !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Whitee,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Payments, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Record Payment")
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Date Picker
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = paymentDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { paymentDate = it }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Bill Selector Sheet
    if (showBillSelector) {
        ModalBottomSheet(
            onDismissRequest = { showBillSelector = false },
            containerColor = Whitee
        ) {
            BillSelectorSheet(
                bills = unpaidBills,
                selectedBills = selectedBills,
                currencyFormat = currencyFormat,
                dateFormat = dateFormat,
                onBillToggle = { billId, amount ->
                    selectedBills = if (selectedBills.containsKey(billId)) {
                        selectedBills.toMutableMap().apply { remove(billId) }
                    } else {
                        selectedBills.toMutableMap().apply { put(billId, amount) }
                    }
                },
                onDone = { showBillSelector = false }
            )
        }
    }
}

@Composable
private fun SelectedBillCard(
    bill: BillModel,
    allocatedAmount: Double,
    currencyFormat: NumberFormat,
    dateFormat: SimpleDateFormat,
    onAmountChange: (Double) -> Unit,
    onRemove: () -> Unit
) {
    var amountText by remember(allocatedAmount) { mutableStateOf(allocatedAmount.toString()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            bill.billNumber,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BillStatusChip(bill.status)
                    }
                    Text(
                        "Due: ${dateFormat.format(Date(bill.dueDate))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Text(
                        "Amount Due: ${currencyFormat.format(bill.amountDue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Blue
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Close, "Remove", tint = Color(0xFFC62828))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    it.toDoubleOrNull()?.let { amount -> onAmountChange(amount) }
                },
                label = { Text("Allocate Amount") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                leadingIcon = { Text("Rs.") },
                trailingIcon = {
                    TextButton(
                        onClick = {
                            amountText = bill.amountDue.toString()
                            onAmountChange(bill.amountDue)
                        }
                    ) {
                        Text("Full", style = MaterialTheme.typography.labelSmall)
                    }
                }
            )
        }
    }
}

@Composable
private fun BillSelectorSheet(
    bills: List<BillModel>,
    selectedBills: Map<String, Double>,
    currencyFormat: NumberFormat,
    dateFormat: SimpleDateFormat,
    onBillToggle: (String, Double) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Select Bills",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onDone) {
                Text("Done")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (bills.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No unpaid bills for this vendor",
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 400.dp)
            ) {
                items(bills) { bill ->
                    val isSelected = selectedBills.containsKey(bill.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBillToggle(bill.id, bill.amountDue) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Blue.copy(alpha = 0.1f) else Whitee
                        ),
                        border = if (isSelected) CardDefaults.outlinedCardBorder() else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onBillToggle(bill.id, bill.amountDue) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        bill.billNumber,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BillStatusChip(bill.status)
                                }
                                Text(
                                    "Due: ${dateFormat.format(Date(bill.dueDate))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                currencyFormat.format(bill.amountDue),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (bill.status == BillStatus.OVERDUE) Color(0xFFC62828) else Blue
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
