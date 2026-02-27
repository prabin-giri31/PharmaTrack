package com.example.pharmatrack.view

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.model.*
import com.example.pharmatrack.repository.*
import com.example.pharmatrack.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class InvoiceScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                CreateInvoiceScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val invoiceRepo = remember { InvoiceRepoImpl() }
    val customerRepo = remember { CustomerRepoImpl() }
    val itemRepo = remember { ItemRepoImpl() }

    var customers by remember { mutableStateOf<List<CustomerModel>>(emptyList()) }
    var items by remember { mutableStateOf<List<ItemModel>>(emptyList()) }

    // Invoice State
    var selectedCustomer by remember { mutableStateOf<CustomerModel?>(null) }
    var lineItems by remember { mutableStateOf<List<InvoiceLineItem>>(emptyList()) }
    var discountAmount by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var dueDays by remember { mutableStateOf("30") }

    // Dialogs
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showItemPicker by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    // Load data
    LaunchedEffect(Unit) {
        customerRepo.getCustomers { list, _ -> customers = list ?: emptyList() }
        itemRepo.getItems { list, _ -> items = list ?: emptyList() }
    }

    // Calculations
    val taxRate = 0.13
    val subtotal = lineItems.sumOf { it.quantity * it.unitPrice }
    val taxAmount = subtotal * taxRate
    val discount = discountAmount.toDoubleOrNull() ?: 0.0
    val totalAmount = subtotal + taxAmount - discount

    // Generate invoice number
    val invoiceNumber = remember {
        val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        "INV-$date-${(1000..9999).random()}"
    }

    // Calculate due date
    val dueDate = remember(dueDays) {
        val days = dueDays.toIntOrNull() ?: 30
        System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000L)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Invoice") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Blue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Invoice Number
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Invoice Number", fontSize = 12.sp, color = Color.Gray)
                            Text(invoiceNumber, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Blue)
                        }
                        Icon(Icons.Default.Receipt, "Invoice", tint = Blue, modifier = Modifier.size(32.dp))
                    }
                }
            }

            // Customer Selection
            item {
                Text("Bill To", fontWeight = FontWeight.SemiBold)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomerPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (selectedCustomer != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Blue.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        selectedCustomer!!.name.take(2).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = Blue
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(selectedCustomer!!.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${selectedCustomer!!.address}, ${selectedCustomer!!.city}",
                                        fontSize = 12.sp,
                                        color = Color.Gray,
                                        maxLines = 1
                                    )
                                }
                            }
                        } else {
                            Text("Select Customer", color = Color.Gray)
                        }
                        Icon(Icons.Default.ChevronRight, "Select", tint = Color.Gray)
                    }
                }
            }

            // Due Date
            item {
                Text("Payment Terms", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = dueDays,
                        onValueChange = { dueDays = it },
                        label = { Text("Days") },
                        modifier = Modifier.width(100.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text("days from today")
                    Spacer(modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Due Date", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(dueDate)),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Line Items Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Line Items", fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { showItemPicker = true }) {
                        Icon(Icons.Default.Add, "Add", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            }

            if (lineItems.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Icons.Default.ListAlt,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Gray.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No items added", color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { showItemPicker = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Blue)
                            ) {
                                Text("Add Items")
                            }
                        }
                    }
                }
            } else {
                items(lineItems) { item ->
                    InvoiceLineItemCard(
                        item = item,
                        onQuantityChange = { newQty ->
                            lineItems = lineItems.map {
                                if (it.itemId == item.itemId) {
                                    val newTotal = newQty * it.unitPrice * (1 + taxRate) - it.discount
                                    it.copy(quantity = newQty, total = newTotal)
                                } else it
                            }
                        },
                        onRemove = {
                            lineItems = lineItems.filter { it.itemId != item.itemId }
                        }
                    )
                }
            }

            // Discount
            item {
                Text("Discount", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = discountAmount,
                    onValueChange = { discountAmount = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = { Text("Rs.", modifier = Modifier.padding(start = 12.dp)) }
                )
            }

            // Notes
            item {
                Text("Notes (Optional)", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add notes for this invoice") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Invoice Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.05f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Invoice Summary", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        InvoiceSummaryRow("Subtotal", formatCurrency(subtotal))
                        InvoiceSummaryRow("Tax (13%)", formatCurrency(taxAmount))
                        InvoiceSummaryRow("Discount", "-${formatCurrency(discount)}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        InvoiceSummaryRow("Total Due", formatCurrency(totalAmount), bold = true)
                    }
                }
            }

            // Create Invoice Button
            item {
                Button(
                    onClick = {
                        if (selectedCustomer == null) {
                            Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (lineItems.isEmpty()) {
                            Toast.makeText(context, "Please add at least one item", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isLoading = true
                        val invoice = InvoiceModel(
                            invoiceId = "",
                            invoiceNumber = invoiceNumber,
                            orderId = "",
                            customerId = selectedCustomer!!.customerId,
                            customerName = selectedCustomer!!.name,
                            customerAddress = "${selectedCustomer!!.address}, ${selectedCustomer!!.city}",
                            lineItems = lineItems,
                            subtotal = subtotal,
                            taxAmount = taxAmount,
                            discountAmount = discount,
                            totalAmount = totalAmount,
                            paidAmount = 0.0,
                            dueAmount = totalAmount,
                            status = InvoiceStatus.SENT,
                            dueDate = dueDate,
                            payments = emptyList(),
                            notes = notes,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )

                        invoiceRepo.createInvoice(invoice) { success, message ->
                            isLoading = false
                            if (success) {
                                Toast.makeText(context, "Invoice created successfully!", Toast.LENGTH_SHORT).show()
                                onBack()
                            } else {
                                Toast.makeText(context, message ?: "Failed to create invoice", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Default.Send, "Create")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create & Send Invoice", fontSize = 16.sp)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Customer Picker Dialog
    if (showCustomerPicker) {
        InvoiceCustomerPickerDialog(
            customers = customers,
            onSelect = { customer ->
                selectedCustomer = customer
                showCustomerPicker = false
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    // Item Picker Dialog
    if (showItemPicker) {
        InvoiceItemPickerDialog(
            items = items,
            existingItems = lineItems.map { it.itemId },
            taxRate = taxRate,
            onSelect = { item, qty ->
                val itemTotal = qty * item.price * (1 + taxRate)
                val newItem = InvoiceLineItem(
                    itemId = item.id,
                    itemName = item.name,
                    description = item.description,
                    quantity = qty,
                    unitPrice = item.price,
                    taxRate = taxRate,
                    discount = 0.0,
                    total = itemTotal
                )
                lineItems = lineItems + newItem
                showItemPicker = false
            },
            onDismiss = { showItemPicker = false }
        )
    }
}

@Composable
fun InvoiceLineItemCard(
    item: InvoiceLineItem,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(item.itemName, fontWeight = FontWeight.Medium)
                Text(
                    "Rs. ${NumberFormat.getNumberInstance().format(item.unitPrice)} + 13% tax",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (item.quantity > 1) onQuantityChange(item.quantity - 1) },
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color.Gray.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(Icons.Default.Remove, "Decrease", modifier = Modifier.size(16.dp))
                }
                Text(
                    "${item.quantity}",
                    modifier = Modifier.padding(horizontal = 12.dp),
                    fontWeight = FontWeight.Medium
                )
                IconButton(
                    onClick = { onQuantityChange(item.quantity + 1) },
                    modifier = Modifier
                        .size(32.dp)
                        .background(Blue.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(Icons.Default.Add, "Increase", modifier = Modifier.size(16.dp), tint = Blue)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatCurrency(item.total),
                    fontWeight = FontWeight.Bold,
                    color = Blue
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        "Remove",
                        tint = Color(0xFFF44336),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceCustomerPickerDialog(
    customers: List<CustomerModel>,
    onSelect: (CustomerModel) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCustomers = customers.filter {
        it.name.contains(searchQuery, true) || it.phone.contains(searchQuery)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Customer", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search...") },
                    leadingIcon = { Icon(Icons.Default.Search, "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCustomers) { customer ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(customer) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Blue.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        customer.name.take(2).uppercase(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Blue
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(customer.name, fontWeight = FontWeight.Medium)
                                    Text(customer.city, fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceItemPickerDialog(
    items: List<ItemModel>,
    existingItems: List<String>,
    taxRate: Double,
    onSelect: (ItemModel, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<ItemModel?>(null) }
    var quantity by remember { mutableStateOf("1") }

    val availableItems = items.filter {
        it.id !in existingItems &&
        (it.name.contains(searchQuery, true) || it.category.contains(searchQuery, true))
    }

    if (selectedItem != null) {
        val priceWithTax = selectedItem!!.price * (1 + taxRate)
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            title = { Text("Add ${selectedItem!!.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Unit Price: Rs. ${NumberFormat.getNumberInstance().format(selectedItem!!.price)}")
                    Text("With Tax (13%): Rs. ${NumberFormat.getNumberInstance().format(priceWithTax)}", color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Quantity") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    val qty = quantity.toIntOrNull() ?: 1
                    if (qty > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Line Total: Rs. ${NumberFormat.getNumberInstance().format(qty * priceWithTax)}",
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = quantity.toIntOrNull() ?: 1
                        if (qty > 0) {
                            onSelect(selectedItem!!, qty)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedItem = null }) {
                    Text("Cancel")
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Select Item", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search items...") },
                        leadingIcon = { Icon(Icons.Default.Search, "Search") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableItems) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedItem = item },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.Medium)
                                        Text(item.category, fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Text(
                                        "Rs. ${NumberFormat.getNumberInstance().format(item.price)}",
                                        fontWeight = FontWeight.Bold,
                                        color = Blue
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun InvoiceSummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray)
        Text(
            value,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (bold) 18.sp else 14.sp
        )
    }
}

private fun formatCurrency(amount: Double): String {
    return "Rs. ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}
