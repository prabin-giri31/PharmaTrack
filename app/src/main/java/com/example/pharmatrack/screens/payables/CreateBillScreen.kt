package com.example.pharmatrack.screens.payables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
fun CreateBillScreen(
    viewModel: PayablesViewModel,
    purchaseViewModel: PurchaseViewModel,
    onNavigateBack: () -> Unit,
    existingBillId: String? = null
) {
    val vendors by purchaseViewModel.vendors.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Form state
    var selectedVendor by remember { mutableStateOf<VendorModel?>(null) }
    var billDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueDate by remember { mutableStateOf(System.currentTimeMillis() + (15 * 24 * 60 * 60 * 1000L)) }
    var lineItems by remember { mutableStateOf(listOf(BillLineItem())) }
    var notes by remember { mutableStateOf("") }
    var linkedPOId by remember { mutableStateOf<String?>(null) }
    var linkedPONumber by remember { mutableStateOf<String?>(null) }
    var isDraft by remember { mutableStateOf(false) }

    var showVendorDropdown by remember { mutableStateOf(false) }
    var showBillDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    // Calculate totals
    val subTotal = lineItems.sumOf { it.amount }
    val tax = subTotal * 0.13
    val total = subTotal + tax

    LaunchedEffect(Unit) {
        purchaseViewModel.loadVendors()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (existingBillId != null) "Edit Bill" else "Create Bill") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, "Cancel", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blue,
                    titleContentColor = Whitee
                ),
                actions = {
                    TextButton(
                        onClick = {
                            isDraft = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Whitee)
                    ) {
                        Text("Save Draft")
                    }
                }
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
                    "Vendor Details",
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
                        isError = selectedVendor == null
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

            // Dates
            item {
                Text(
                    "Bill Dates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = dateFormat.format(Date(billDate)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bill Date") },
                        trailingIcon = {
                            IconButton(onClick = { showBillDatePicker = true }) {
                                Icon(Icons.Default.CalendarToday, null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = dateFormat.format(Date(dueDate)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Due Date") },
                        trailingIcon = {
                            IconButton(onClick = { showDueDatePicker = true }) {
                                Icon(Icons.Default.Event, null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Line Items Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Line Items",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAddItemDialog = true }) {
                        Icon(Icons.Default.Add, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }

            // Line Items List
            if (lineItems.isEmpty() || (lineItems.size == 1 && lineItems[0].description.isBlank())) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAddItemDialog = true },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Add line items",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(lineItems.filter { it.description.isNotBlank() }) { index, item ->
                    LineItemCard(
                        item = item,
                        index = index,
                        currencyFormat = currencyFormat,
                        onEdit = {
                            editingItemIndex = index
                            showAddItemDialog = true
                        },
                        onDelete = {
                            lineItems = lineItems.toMutableList().apply { removeAt(index) }
                        }
                    )
                }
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
                            Text("Subtotal")
                            Text(currencyFormat.format(subTotal))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tax (13%)")
                            Text(currencyFormat.format(tax))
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
                                currencyFormat.format(total),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Blue
                            )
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
                    minLines = 3,
                    maxLines = 5
                )
            }

            // Submit Buttons
            item {
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (selectedVendor != null && lineItems.any { it.description.isNotBlank() }) {
                            val bill = BillModel(
                                id = existingBillId ?: UUID.randomUUID().toString(),
                                billNumber = viewModel.generateBillNumber(),
                                vendorId = selectedVendor!!.vendorId,
                                vendorName = selectedVendor!!.name,
                                billDate = billDate,
                                dueDate = dueDate,
                                status = if (isDraft) BillStatus.DRAFT else BillStatus.OPEN,
                                lineItems = lineItems.filter { it.description.isNotBlank() },
                                subTotal = subTotal,
                                tax = tax,
                                totalAmount = total,
                                paidAmount = 0.0,
                                amountDue = total,
                                linkedPOId = linkedPOId ?: "",
                                linkedPONumber = linkedPONumber ?: "",
                                notes = notes
                            )
                            viewModel.createBill(bill) { success, error ->
                                if (success) {
                                    onNavigateBack()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedVendor != null && 
                              lineItems.any { it.description.isNotBlank() } && 
                              !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Whitee,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Save, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDraft) "Save Draft" else "Create Bill")
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Bill Date Picker
    if (showBillDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = billDate)
        DatePickerDialog(
            onDismissRequest = { showBillDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { billDate = it }
                    showBillDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBillDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Due Date Picker
    if (showDueDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dueDate = it }
                    showDueDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Add/Edit Item Dialog
    if (showAddItemDialog) {
        val editingItem = editingItemIndex?.let { lineItems.getOrNull(it) }
        
        AddLineItemDialog(
            existingItem = editingItem,
            onDismiss = {
                showAddItemDialog = false
                editingItemIndex = null
            },
            onSave = { item ->
                lineItems = if (editingItemIndex != null) {
                    lineItems.toMutableList().apply { set(editingItemIndex!!, item) }
                } else {
                    if (lineItems.size == 1 && lineItems[0].description.isBlank()) {
                        listOf(item)
                    } else {
                        lineItems + item
                    }
                }
                showAddItemDialog = false
                editingItemIndex = null
            }
        )
    }
}

@Composable
private fun LineItemCard(
    item: BillLineItem,
    index: Int,
    currencyFormat: NumberFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${item.quantity} ${item.unit} × ${currencyFormat.format(item.rate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Text(
                currencyFormat.format(item.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, "Edit", tint = Blue)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFC62828))
            }
        }
    }
}

@Composable
private fun AddLineItemDialog(
    existingItem: BillLineItem?,
    onDismiss: () -> Unit,
    onSave: (BillLineItem) -> Unit
) {
    var description by remember { mutableStateOf(existingItem?.description ?: "") }
    var quantity by remember { mutableStateOf(existingItem?.quantity?.toString() ?: "") }
    var unit by remember { mutableStateOf(existingItem?.unit ?: "Strip") }
    var rate by remember { mutableStateOf(existingItem?.rate?.toString() ?: "") }

    val calculatedAmount = (quantity.toIntOrNull() ?: 0) * (rate.toDoubleOrNull() ?: 0.0)
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingItem != null) "Edit Item" else "Add Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Qty *") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text("Rate *") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    leadingIcon = { Text("Rs.") }
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Amount", color = Blue)
                        Text(
                            currencyFormat.format(calculatedAmount),
                            fontWeight = FontWeight.Bold,
                            color = Blue
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantity.toIntOrNull() ?: 0
                    val rt = rate.toDoubleOrNull() ?: 0.0
                    if (description.isNotBlank() && qty > 0 && rt > 0) {
                        onSave(
                            BillLineItem(
                                itemId = existingItem?.itemId ?: UUID.randomUUID().toString(),
                                description = description,
                                quantity = qty,
                                unit = unit,
                                rate = rt,
                                amount = qty * rt
                            )
                        )
                    }
                },
                enabled = description.isNotBlank() && 
                         (quantity.toIntOrNull() ?: 0) > 0 && 
                         (rate.toDoubleOrNull() ?: 0.0) > 0
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
