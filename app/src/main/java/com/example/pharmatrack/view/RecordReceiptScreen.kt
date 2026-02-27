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
import java.text.SimpleDateFormat
import java.util.*

class RecordReceiptScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val poId = intent.getStringExtra("poId")
        val receiveId = intent.getStringExtra("receiveId")
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Record Receipt"
                ) {
                    RecordReceiptContent(
                        preselectedPOId = poId,
                        existingReceiveId = receiveId,
                        onReceiptRecorded = { finish() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordReceiptContent(
    preselectedPOId: String? = null,
    existingReceiveId: String? = null,
    viewModel: PurchaseViewModel = viewModel(),
    onReceiptRecorded: () -> Unit
) {
    val context = LocalContext.current

    val purchaseOrders by viewModel.purchaseOrders.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Filter POs that can receive goods
    val receivablePOs = purchaseOrders.filter { it.status in listOf(POStatus.SENT, POStatus.PARTIAL, POStatus.APPROVED) }

    // Form state
    var selectedPO by remember { mutableStateOf<PurchaseOrderModel?>(null) }
    var deliveryNote by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var receivedItems by remember { mutableStateOf<Map<String, ReceiveItemState>>(emptyMap()) }

    // UI state
    var poExpanded by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Pre-select PO if provided
    LaunchedEffect(preselectedPOId, purchaseOrders) {
        if (preselectedPOId != null && selectedPO == null) {
            selectedPO = purchaseOrders.find { it.poId == preselectedPOId }
        }
    }

    // Initialize received items when PO is selected
    LaunchedEffect(selectedPO) {
        selectedPO?.let { po ->
            receivedItems = po.lineItems.associate { item ->
                item.itemId to ReceiveItemState(
                    itemId = item.itemId,
                    itemName = item.itemName,
                    unit = "",
                    orderedQuantity = item.quantity,
                    previouslyReceived = item.receivedQuantity,
                    currentReceiving = 0,
                    batchNumber = "",
                    expiryDate = System.currentTimeMillis() + (365L * 24 * 60 * 60 * 1000) // 1 year default
                )
            }
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccess()
            onReceiptRecorded()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Validation
    val hasReceivedItems = receivedItems.values.any { it.currentReceiving > 0 }
    val allBatchesValid = receivedItems.values.filter { it.currentReceiving > 0 }.all { it.batchNumber.isNotBlank() }
    val allQuantitiesValid = receivedItems.values.all { 
        it.currentReceiving >= 0 && 
        (it.previouslyReceived + it.currentReceiving) <= it.orderedQuantity 
    }
    val isFormValid = selectedPO != null && hasReceivedItems && allBatchesValid && allQuantitiesValid

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomAppBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                Button(
                    onClick = {
                        if (isFormValid) {
                            showConfirmDialog = true
                        } else {
                            showErrors = true
                            val errorMsg = when {
                                selectedPO == null -> "Please select a purchase order"
                                !hasReceivedItems -> "Please enter received quantities"
                                !allBatchesValid -> "Please enter batch numbers for all received items"
                                !allQuantitiesValid -> "Received quantity cannot exceed ordered quantity"
                                else -> "Please complete the form"
                            }
                            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record Receipt", fontWeight = FontWeight.Bold)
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
            // PO Selection Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Purchase Order *", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        ExposedDropdownMenuBox(
                            expanded = poExpanded,
                            onExpandedChange = { poExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedPO?.let { "${it.poNumber} - ${it.vendorName}" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                placeholder = { Text("Select a purchase order") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = poExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                isError = showErrors && selectedPO == null
                            )
                            ExposedDropdownMenu(
                                expanded = poExpanded,
                                onDismissRequest = { poExpanded = false }
                            ) {
                                if (receivablePOs.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No POs available for receiving", color = Color.Gray) },
                                        onClick = { poExpanded = false }
                                    )
                                } else {
                                    receivablePOs.forEach { po ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Row(
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(po.poNumber, fontWeight = FontWeight.Bold)
                                                        POStatusChip(po.status)
                                                    }
                                                    Text(po.vendorName, fontSize = 12.sp, color = Color.Gray)
                                                    Text("${po.lineItems.size} items", fontSize = 11.sp, color = Blue)
                                                }
                                            },
                                            onClick = {
                                                selectedPO = po
                                                poExpanded = false
                                            }
                                        )
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }

                        if (selectedPO != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Blue.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Vendor: ${selectedPO!!.vendorName}", fontSize = 12.sp)
                                    Text("Items: ${selectedPO!!.lineItems.size}", fontSize = 12.sp, color = Color.Gray)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Status", fontSize = 11.sp, color = Color.Gray)
                                    POStatusChip(selectedPO!!.status)
                                }
                            }
                        }
                    }
                }
            }

            // Delivery Note Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Delivery Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = deliveryNote,
                            onValueChange = { deliveryNote = it },
                            label = { Text("Delivery Note / Invoice #") },
                            placeholder = { Text("Enter delivery note number") },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }

            // Items to Receive
            if (selectedPO != null && receivedItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Items to Receive", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        TextButton(onClick = {
                            // Set all remaining quantities
                            receivedItems = receivedItems.mapValues { (_, state) ->
                                val remaining = state.orderedQuantity - state.previouslyReceived
                                state.copy(currentReceiving = maxOf(0, remaining))
                            }
                        }) {
                            Text("Receive All")
                        }
                    }
                }

                items(receivedItems.entries.toList()) { (itemId, state) ->
                    ReceiveItemCard(
                        state = state,
                        showError = showErrors && state.currentReceiving > 0 && state.batchNumber.isBlank(),
                        onQuantityChange = { qty ->
                            receivedItems = receivedItems.toMutableMap().apply {
                                this[itemId] = state.copy(currentReceiving = qty)
                            }
                        },
                        onBatchChange = { batch ->
                            receivedItems = receivedItems.toMutableMap().apply {
                                this[itemId] = state.copy(batchNumber = batch)
                            }
                        },
                        onExpiryChange = { expiry ->
                            receivedItems = receivedItems.toMutableMap().apply {
                                this[itemId] = state.copy(expiryDate = expiry)
                            }
                        }
                    )
                }
            }

            // Notes Card
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Additional Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            placeholder = { Text("Any notes about this delivery...") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }
            }

            // Summary Card
            if (hasReceivedItems) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Receipt Summary", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(8.dp))

                            val totalReceiving = receivedItems.values.sumOf { it.currentReceiving }
                            val itemsReceiving = receivedItems.values.count { it.currentReceiving > 0 }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Items receiving:")
                                Text("$itemsReceiving", fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total quantity:")
                                Text("$totalReceiving units", fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }

    // Confirm Dialog
    if (showConfirmDialog && selectedPO != null) {
        val receivingItems = receivedItems.values.filter { it.currentReceiving > 0 }
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Receipt") },
            text = {
                Column {
                    Text("You are recording receipt for:")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("PO: ${selectedPO!!.poNumber}", fontWeight = FontWeight.Bold)
                    Text("Items: ${receivingItems.size}", color = Color.Gray)
                    Text("Total Qty: ${receivingItems.sumOf { it.currentReceiving }} units", color = Blue)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("This will update inventory levels.", fontSize = 12.sp, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lineItems = receivedItems.values
                            .filter { it.currentReceiving > 0 }
                            .map { state ->
                                ReceiveLineItem(
                                    itemId = state.itemId,
                                    itemName = state.itemName,
                                    orderedQty = state.orderedQuantity,
                                    receivedQty = state.currentReceiving,
                                    batchNumber = state.batchNumber,
                                    expiryDate = state.expiryDate
                                )
                            }

                        val receive = PurchaseReceiveModel(
                            receiveId = UUID.randomUUID().toString(),
                            receiveNumber = "GRN-${System.currentTimeMillis().toString().takeLast(8)}",
                            poId = selectedPO!!.poId,
                            poNumber = selectedPO!!.poNumber,
                            vendorId = selectedPO!!.vendorId,
                            vendorName = selectedPO!!.vendorName,
                            status = ReceiveStatus.PENDING,
                            lineItems = lineItems,
                            totalOrdered = selectedPO!!.lineItems.sumOf { it.quantity },
                            totalReceived = lineItems.sumOf { it.receivedQty },
                            receivedDate = System.currentTimeMillis(),
                            receivedBy = "Current User",
                            notes = if (deliveryNote.isNotBlank()) "Delivery Note: $deliveryNote\n$notes" else notes,
                            createdAt = System.currentTimeMillis()
                        )

                        viewModel.createPurchaseReceive(receive)
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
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
}

data class ReceiveItemState(
    val itemId: String,
    val itemName: String,
    val unit: String,
    val orderedQuantity: Int,
    val previouslyReceived: Int,
    val currentReceiving: Int,
    val batchNumber: String,
    val expiryDate: Long
)

@Composable
fun ReceiveItemCard(
    state: ReceiveItemState,
    showError: Boolean,
    onQuantityChange: (Int) -> Unit,
    onBatchChange: (String) -> Unit,
    onExpiryChange: (Long) -> Unit
) {
    val context = LocalContext.current
    val remaining = state.orderedQuantity - state.previouslyReceived
    var showDatePicker by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (state.currentReceiving > 0) Color(0xFF4CAF50).copy(alpha = 0.05f) else Color.White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Item Name & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.itemName, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("Ordered: ${state.orderedQuantity} ${state.unit}", fontSize = 12.sp, color = Color.Gray)
                    if (state.previouslyReceived > 0) {
                        Text(
                            "Previously received: ${state.previouslyReceived}",
                            fontSize = 11.sp,
                            color = Blue
                        )
                    }
                }
                Text(
                    "Remaining: $remaining",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (remaining > 0) Color(0xFFFF9800) else Color(0xFF4CAF50)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Quantity Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Receiving Quantity", fontSize = 13.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    IconButton(
                        onClick = { if (state.currentReceiving > 0) onQuantityChange(state.currentReceiving - 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "${state.currentReceiving}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .width(50.dp)
                            .wrapContentWidth(Alignment.CenterHorizontally)
                    )
                    IconButton(
                        onClick = { if (state.currentReceiving < remaining) onQuantityChange(state.currentReceiving + 1) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Batch & Expiry (shown when receiving > 0)
            if (state.currentReceiving > 0) {
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = state.batchNumber,
                    onValueChange = onBatchChange,
                    label = { Text("Batch Number *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {{ Text("Batch number is required") }} else null
                )

                OutlinedTextField(
                    value = formatDate(state.expiryDate),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Expiry Date") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )
            }

            // Quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { onQuantityChange(0) },
                    enabled = state.currentReceiving > 0
                ) {
                    Text("Clear", fontSize = 12.sp)
                }
                TextButton(onClick = { onQuantityChange(remaining) }) {
                    Text("Receive All ($remaining)", fontSize = 12.sp)
                }
            }
        }
    }

    // Date Picker
    if (showDatePicker) {
        val calendar = Calendar.getInstance().apply { timeInMillis = state.expiryDate }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val newCalendar = Calendar.getInstance()
                newCalendar.set(year, month, day)
                onExpiryChange(newCalendar.timeInMillis)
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
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}
