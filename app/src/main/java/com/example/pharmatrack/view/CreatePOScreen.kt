package com.example.pharmatrack.view

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.*
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.PurchaseViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class CreatePOScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vendorId = intent.getStringExtra("vendorId")
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Create Purchase Order"
                ) {
                    CreatePOContent(
                        preselectedVendorId = vendorId,
                        onPOCreated = { finish() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePOContent(
    preselectedVendorId: String? = null,
    viewModel: PurchaseViewModel = viewModel(),
    onPOCreated: () -> Unit
) {
    val context = LocalContext.current

    val vendors by viewModel.vendors.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Form state
    var selectedVendor by remember { mutableStateOf<VendorModel?>(null) }
    var expectedDelivery by remember { mutableLongStateOf(System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L)) } // 7 days from now
    var notes by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("0") }
    var lineItems by remember { mutableStateOf<List<POLineItem>>(emptyList()) }

    // UI state
    var vendorExpanded by remember { mutableStateOf(false) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var saveAsDraft by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Pre-select vendor if provided
    LaunchedEffect(preselectedVendorId, vendors) {
        if (preselectedVendorId != null && selectedVendor == null) {
            selectedVendor = vendors.find { it.vendorId == preselectedVendorId }
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccess()
            onPOCreated()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Calculate totals
    val subtotal = lineItems.sumOf { it.total }
    val discountAmount = discount.toDoubleOrNull() ?: 0.0
    val taxRate = 0.13
    val taxAmount = (subtotal - discountAmount) * taxRate
    val totalAmount = subtotal - discountAmount + taxAmount

    // Validation
    val isVendorValid = selectedVendor != null
    val hasItems = lineItems.isNotEmpty()
    val isFormValid = isVendorValid && hasItems

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomAppBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isFormValid) {
                                saveAsDraft = true
                                showConfirmDialog = true
                            } else {
                                showErrors = true
                                Toast.makeText(context, "Please complete the form", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Draft")
                    }
                    Button(
                        onClick = {
                            if (isFormValid) {
                                saveAsDraft = false
                                showConfirmDialog = true
                            } else {
                                showErrors = true
                                Toast.makeText(context, "Please complete the form", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send PO")
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vendor Selection Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Vendor *", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        ExposedDropdownMenuBox(
                            expanded = vendorExpanded,
                            onExpandedChange = { vendorExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedVendor?.name ?: "",
                                onValueChange = {},
                                readOnly = true,
                                placeholder = { Text("Select a vendor") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vendorExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                isError = showErrors && !isVendorValid,
                                supportingText = if (showErrors && !isVendorValid) {{ Text("Please select a vendor") }} else null
                            )
                            ExposedDropdownMenu(
                                expanded = vendorExpanded,
                                onDismissRequest = { vendorExpanded = false }
                            ) {
                                vendors.filter { it.activeStatus }.forEach { vendor ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(vendor.name, fontWeight = FontWeight.Medium)
                                                Text(
                                                    vendor.category.name.replace("_", " "),
                                                    fontSize = 12.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedVendor = vendor
                                            vendorExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (selectedVendor != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Blue.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Blue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Payment Terms: ${selectedVendor!!.paymentTerms.name.replace("_", " ")}", fontSize = 12.sp)
                                    Text("Contact: ${selectedVendor!!.contactPerson}", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }

            // Delivery Date Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Expected Delivery", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = formatDate(expectedDelivery),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                        )
                    }
                }
            }

            // Line Items Card
            item {
                Card(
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
                            Text("Line Items *", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            TextButton(onClick = { showAddItemSheet = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Add Item")
                            }
                        }

                        if (showErrors && !hasItems) {
                            Text(
                                "Please add at least one item",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Line Items List
            items(lineItems) { item ->
                CreatePOLineItemCard(
                    item = item,
                    onRemove = {
                        lineItems = lineItems.filter { it.itemId != item.itemId }
                    },
                    onUpdateQuantity = { newQty ->
                        lineItems = lineItems.map {
                            if (it.itemId == item.itemId) {
                                it.copy(quantity = newQty, total = (newQty * it.unitPrice))
                            } else it
                        }
                    }
                )
            }

            if (lineItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No items added", color = Color.Gray)
                            TextButton(onClick = { showAddItemSheet = true }) {
                                Text("Add your first item")
                            }
                        }
                    }
                }
            }

            // Discount & Notes Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Additional Details", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        OutlinedTextField(
                            value = discount,
                            onValueChange = { discount = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Discount (Rs.)") },
                            leadingIcon = { Icon(Icons.Default.LocalOffer, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes") },
                            placeholder = { Text("Any special instructions...") },
                            leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }
            }

            // Total Summary Card
            if (lineItems.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Order Summary", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal (${lineItems.size} items)")
                                Text(formatCurrency(subtotal))
                            }
                            
                            if (discountAmount > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Discount")
                                    Text("-${formatCurrency(discountAmount)}", color = Color(0xFF4CAF50))
                                }
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tax (13% VAT)")
                                Text(formatCurrency(taxAmount))
                            }
                            
                            HorizontalDivider()
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(formatCurrency(totalAmount), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Blue)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val calendar = Calendar.getInstance().apply { timeInMillis = expectedDelivery }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val newCalendar = Calendar.getInstance()
                newCalendar.set(year, month, day)
                expectedDelivery = newCalendar.timeInMillis
                showDatePicker = false
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis()
            show()
        }
        showDatePicker = false
    }

    // Add Item Bottom Sheet
    if (showAddItemSheet) {
        ModalBottomSheet(onDismissRequest = { showAddItemSheet = false }) {
            AddPOItemSheet(
                existingItems = lineItems,
                onAddItem = { newItem ->
                    lineItems = lineItems + newItem
                    showAddItemSheet = false
                },
                onCancel = { showAddItemSheet = false }
            )
        }
    }

    // Confirm Dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(if (saveAsDraft) "Save as Draft?" else "Send Purchase Order?") },
            text = {
                Column {
                    Text(
                        if (saveAsDraft) "This PO will be saved as a draft and can be edited later."
                        else "This PO will be sent to ${selectedVendor?.name}. Make sure all details are correct."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total: ${formatCurrency(totalAmount)}", fontWeight = FontWeight.Bold, color = Blue)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val po = PurchaseOrderModel(
                            poId = UUID.randomUUID().toString(),
                            poNumber = "PO-${System.currentTimeMillis().toString().takeLast(8)}",
                            vendorId = selectedVendor!!.vendorId,
                            vendorName = selectedVendor!!.name,
                            status = if (saveAsDraft) POStatus.DRAFT else POStatus.SENT,
                            lineItems = lineItems,
                            subtotal = subtotal,
                            discountAmount = discountAmount,
                            taxAmount = taxAmount,
                            totalAmount = totalAmount,
                            expectedDelivery = expectedDelivery,
                            notes = notes,
                            createdAt = System.currentTimeMillis(),
                            createdBy = "Current User",
                            updatedAt = System.currentTimeMillis()
                        )
                        viewModel.createPurchaseOrder(po)
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text(if (saveAsDraft) "Save" else "Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CreatePOLineItemCard(
    item: POLineItem,
    onRemove: () -> Unit,
    onUpdateQuantity: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.itemName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatCurrency(item.unitPrice), fontSize = 12.sp, color = Color.Gray)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.Gray, modifier = Modifier.size(18.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quantity controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    IconButton(
                        onClick = { if (item.quantity > 1) onUpdateQuantity(item.quantity - 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "${item.quantity}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    IconButton(
                        onClick = { onUpdateQuantity(item.quantity + 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                    }
                }
                
                Text(formatCurrency(item.total), fontWeight = FontWeight.Bold, color = Blue)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPOItemSheet(
    existingItems: List<POLineItem>,
    onAddItem: (POLineItem) -> Unit,
    onCancel: () -> Unit
) {
    // Mock items list - in real app, this would come from Items repository
    val availableItems = remember {
        listOf(
            Triple("item_001", "Paracetamol 500mg", 15.0),
            Triple("item_002", "Amoxicillin 250mg", 25.0),
            Triple("item_003", "Ibuprofen 400mg", 18.0),
            Triple("item_004", "Cetirizine 10mg", 12.0),
            Triple("item_005", "Omeprazole 20mg", 35.0),
            Triple("item_006", "Metformin 500mg", 8.0),
            Triple("item_007", "Amlodipine 5mg", 22.0),
            Triple("item_008", "Vitamin C 500mg", 10.0),
            Triple("item_009", "Calcium + D3", 45.0),
            Triple("item_010", "Multivitamin Tablets", 55.0)
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var quantity by remember { mutableStateOf("1") }

    val filteredItems = availableItems.filter {
        it.second.contains(searchQuery, ignoreCase = true) &&
        existingItems.none { existing -> existing.itemId == it.first }
    }

    val selectedItem = availableItems.find { it.first == selectedItemId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Add Item", fontWeight = FontWeight.Bold, fontSize = 18.sp)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search items...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Item list
        if (selectedItemId == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredItems) { (id, name, price) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedItemId = id },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Gray.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name)
                            Text(formatCurrency(price), color = Blue, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No items found", color = Color.Gray)
                        }
                    }
                }
            }
        } else {
            // Selected item details
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedItem?.second ?: "", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { selectedItemId = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Change")
                        }
                    }
                    Text("Unit Price: ${formatCurrency(selectedItem?.third ?: 0.0)}", color = Color.Gray)
                }
            }

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it.filter { c -> c.isDigit() } },
                label = { Text("Quantity") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            val qty = quantity.toIntOrNull() ?: 0
            val total = (selectedItem?.third ?: 0.0) * qty

            Text(
                "Total: ${formatCurrency(total)}",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Blue
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    selectedItem?.let { (id, name, price) ->
                        val qty = quantity.toIntOrNull() ?: 1
                        if (qty > 0) {
                            onAddItem(
                                POLineItem(
                                    itemId = id,
                                    itemName = name,
                                    quantity = qty,
                                    unitPrice = price,
                                    total = price * qty,
                                    receivedQuantity = 0
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = selectedItemId != null && (quantity.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Add Item")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

private fun formatCurrency(amount: Double): String {
    return "Rs. ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}
