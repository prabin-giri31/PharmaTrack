package com.example.pharmatrack.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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

class ReceiveDetailScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val receiveId = intent.getStringExtra("receiveId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Receipt Details"
                ) {
                    ReceiveDetailContent(receiveId = receiveId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveDetailContent(receiveId: String, viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val selectedReceive by viewModel.selectedReceive.collectAsState()
    val purchaseReceives by viewModel.purchaseReceives.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showConfirmDialog by remember { mutableStateOf(false) }
    var showDiscrepancyDialog by remember { mutableStateOf(false) }
    var discrepancyNotes by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(receiveId, purchaseReceives) {
        if (selectedReceive == null || selectedReceive?.receiveId != receiveId) {
            val receive = purchaseReceives.find { it.receiveId == receiveId }
            viewModel.selectReceive(receive)
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            selectedReceive?.let { receive ->
                if (receive.status in listOf(ReceiveStatus.PENDING, ReceiveStatus.PARTIAL, ReceiveStatus.COMPLETE)) {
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
                                onClick = { showDiscrepancyDialog = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFF44336)
                                )
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Report Issue")
                            }
                            if (receive.status == ReceiveStatus.COMPLETE) {
                                Button(
                                    onClick = { showConfirmDialog = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Confirm")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        context.startActivity(
                                            Intent(context, RecordReceiptScreen::class.java).apply {
                                                putExtra("poId", receive.poId)
                                                putExtra("receiveId", receive.receiveId)
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Items")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        selectedReceive?.let { receive ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Header
                item {
                    ReceiveDetailHeader(receive)
                }

                // Progress Card
                item {
                    ReceiveProgressCard(receive)
                }

                // Info Cards
                item {
                    ReceiveInfoSection(receive)
                }

                // Line Items Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Received Items", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${receive.lineItems.size} items", color = Color.Gray)
                    }
                }

                // Line Items
                items(receive.lineItems) { item ->
                    ReceiveLineItemCard(item)
                }

                // Notes
                if (receive.notes.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(receive.notes, color = Color.Gray)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(100.dp)) }
            }
        } ?: Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Text("Receipt not found", color = Color.Gray)
            }
        }
    }

    // Confirm Dialog
    if (showConfirmDialog && selectedReceive != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Receipt?") },
            text = {
                Text("This will finalize the goods receipt and update inventory. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.confirmReceipt(selectedReceive!!.receiveId)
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

    // Discrepancy Dialog
    if (showDiscrepancyDialog && selectedReceive != null) {
        AlertDialog(
            onDismissRequest = { showDiscrepancyDialog = false },
            title = { Text("Report Discrepancy") },
            text = {
                Column {
                    Text("Describe the issue with this delivery:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = discrepancyNotes,
                        onValueChange = { discrepancyNotes = it },
                        placeholder = { Text("Damaged items, wrong quantities, etc.") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportDiscrepancy(selectedReceive!!.receiveId, discrepancyNotes)
                        showDiscrepancyDialog = false
                        discrepancyNotes = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)),
                    enabled = discrepancyNotes.isNotBlank()
                ) {
                    Text("Report")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscrepancyDialog = false
                    discrepancyNotes = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ReceiveDetailHeader(receive: PurchaseReceiveModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF4CAF50))
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    receive.receiveNumber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Color.White
                )
                Text(
                    receive.poNumber,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            ReceiveStatusChipLarge(receive.status)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Vendor", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                Text(
                    receive.vendorName,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Received On", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                Text(
                    formatDateTime(receive.receivedDate),
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun ReceiveStatusChipLarge(status: ReceiveStatus) {
    val bgColor = Color.White.copy(alpha = 0.2f)
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            status.name.replace("_", " "),
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ReceiveProgressCard(receive: PurchaseReceiveModel) {
    val progressPercent = if (receive.totalOrdered > 0) {
        (receive.totalReceived.toFloat() / receive.totalOrdered.toFloat()) * 100
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Receipt Progress", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${receive.totalOrdered}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Blue
                    )
                    Text("Ordered", fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${receive.totalReceived}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF4CAF50)
                    )
                    Text("Received", fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${receive.totalOrdered - receive.totalReceived}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFFFF9800)
                    )
                    Text("Pending", fontSize = 12.sp, color = Color.Gray)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            LinearProgressIndicator(
                progress = { progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = when {
                    progressPercent >= 100 -> Color(0xFF4CAF50)
                    progressPercent >= 50 -> Color(0xFF2196F3)
                    else -> Color(0xFFFF9800)
                },
                trackColor = Color.Gray.copy(alpha = 0.2f)
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                "${String.format("%.1f", progressPercent)}% Complete",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
fun ReceiveInfoSection(receive: PurchaseReceiveModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Receipt Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                
                ReceiveInfoRow(Icons.Default.Numbers, "Receipt #", receive.receiveNumber)
                ReceiveInfoRow(Icons.Default.Description, "PO Number", receive.poNumber)
                ReceiveInfoRow(Icons.Default.Business, "Vendor", receive.vendorName)
                ReceiveInfoRow(Icons.Default.Person, "Received By", receive.receivedBy)
                ReceiveInfoRow(Icons.Default.CalendarToday, "Date", formatDateTime(receive.receivedDate))
            }
        }

        // Discrepancy Notes (if exists)
        if (receive.discrepancyNotes.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Discrepancy Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(receive.discrepancyNotes, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun ReceiveInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.sp, color = Color.Gray)
            Text(value, fontSize = 14.sp)
        }
    }
}

@Composable
fun ReceiveLineItemCard(item: ReceiveLineItem) {
    val isComplete = item.receivedQty >= item.orderedQty

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.itemName, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("SKU: ${item.itemSku}", fontSize = 11.sp, color = Color.Gray)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isComplete) Color(0xFF4CAF50) else Color(0xFFFF9800)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isComplete) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Ordered", fontSize = 11.sp, color = Color.Gray)
                    Text("${item.orderedQty}", fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Received", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        "${item.receivedQty}",
                        fontWeight = FontWeight.Bold,
                        color = if (isComplete) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Pending", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        "${maxOf(0, item.orderedQty - item.receivedQty)}",
                        fontWeight = FontWeight.Medium,
                        color = if (isComplete) Color.Gray else Color(0xFFF44336)
                    )
                }
            }

            // Batch Info
            if (item.batchNumber.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Batch: ${item.batchNumber}", fontSize = 11.sp, color = Color.Gray)
                    item.expiryDate?.let { expiry ->
                        Text("Exp: ${formatDate(expiry)}", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}

private fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
}
