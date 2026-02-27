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
fun CreateCreditScreen(
    viewModel: PayablesViewModel,
    purchaseViewModel: PurchaseViewModel,
    onNavigateBack: () -> Unit
) {
    val vendors by purchaseViewModel.vendors.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    // Form State
    var selectedVendor by remember { mutableStateOf<VendorModel?>(null) }
    var creditDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var reason by remember { mutableStateOf(CreditReason.RETURN) }
    var lineItems by remember { mutableStateOf(listOf(CreditLineItem())) }
    var notes by remember { mutableStateOf("") }
    var linkedReceiveId by remember { mutableStateOf<String?>(null) }
    var linkedReceiveNumber by remember { mutableStateOf<String?>(null) }

    var showVendorDropdown by remember { mutableStateOf(false) }
    var showReasonDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }

    // Calculate total
    val totalAmount = lineItems.sumOf { it.amount }

    LaunchedEffect(Unit) {
        purchaseViewModel.loadVendors()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Create Credit Note") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, "Cancel", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFE65100),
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
                    "Credit Details",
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

            // Date and Reason
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = dateFormat.format(Date(creditDate)),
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
                        expanded = showReasonDropdown,
                        onExpandedChange = { showReasonDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = reason.name.lowercase().replaceFirstChar { it.uppercase() },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Reason") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showReasonDropdown) },
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = showReasonDropdown,
                            onDismissRequest = { showReasonDropdown = false }
                        ) {
                            CreditReason.values().forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    onClick = {
                                        reason = r
                                        showReasonDropdown = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            when (r) {
                                                CreditReason.RETURN -> Icons.Default.Undo
                                                CreditReason.DAMAGED -> Icons.Default.BrokenImage
                                                CreditReason.OVERCHARGE -> Icons.Default.PriceChange
                                                CreditReason.DISCOUNT -> Icons.Default.LocalOffer
                                                CreditReason.OTHER -> Icons.Default.MoreHoriz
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

            // Line Items Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Credit Items",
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

            // Line Items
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
                                "Add credit items",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(lineItems.filter { it.description.isNotBlank() }) { index, item ->
                    CreditLineItemCard(
                        item = item,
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

            // Total Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Total Credit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            currencyFormat.format(totalAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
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
                    placeholder = { Text("Reason for credit, reference details...") },
                    minLines = 3,
                    maxLines = 5
                )
            }

            // Submit Button
            item {
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (selectedVendor != null && lineItems.any { it.description.isNotBlank() }) {
                            val credit = VendorCreditModel(
                                id = UUID.randomUUID().toString(),
                                creditNumber = viewModel.generateCreditNumber(),
                                vendorId = selectedVendor!!.vendorId,
                                vendorName = selectedVendor!!.name,
                                creditDate = creditDate,
                                reason = reason,
                                lineItems = lineItems.filter { it.description.isNotBlank() },
                                totalAmount = totalAmount,
                                appliedAmount = 0.0,
                                balanceAmount = totalAmount,
                                status = CreditStatus.OPEN,
                                linkedReceiveId = linkedReceiveId ?: "",
                                linkedReceiveNumber = linkedReceiveNumber ?: "",
                                notes = notes
                            )
                            viewModel.createCredit(credit) { success, _ ->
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Whitee,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.CreditScore, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Credit Note")
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Date Picker
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = creditDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { creditDate = it }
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

    // Add/Edit Item Dialog
    if (showAddItemDialog) {
        val editingItem = editingItemIndex?.let { lineItems.getOrNull(it) }

        AddCreditLineItemDialog(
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
private fun CreditLineItemCard(
    item: CreditLineItem,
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
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE65100)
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
private fun AddCreditLineItemDialog(
    existingItem: CreditLineItem?,
    onDismiss: () -> Unit,
    onSave: (CreditLineItem) -> Unit
) {
    var description by remember { mutableStateOf(existingItem?.description ?: "") }
    var quantity by remember { mutableStateOf(existingItem?.quantity?.toString() ?: "") }
    var unit by remember { mutableStateOf(existingItem?.unit ?: "Unit") }
    var rate by remember { mutableStateOf(existingItem?.rate?.toString() ?: "") }

    val calculatedAmount = (quantity.toIntOrNull() ?: 0) * (rate.toDoubleOrNull() ?: 0.0)
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingItem != null) "Edit Item" else "Add Credit Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g., Damaged items, Return items") }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Amount", color = Color(0xFFE65100))
                        Text(
                            currencyFormat.format(calculatedAmount),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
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
                            CreditLineItem(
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
                         (rate.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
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
