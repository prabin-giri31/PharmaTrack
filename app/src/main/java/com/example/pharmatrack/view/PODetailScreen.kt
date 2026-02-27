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
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class PODetailScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val poId = intent.getStringExtra("poId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "PO Details"
                ) {
                    PODetailContent(poId = poId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PODetailContent(poId: String, viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val selectedPO by viewModel.selectedPO.collectAsState()
    val poTimeline by viewModel.poTimeline.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val tabs = listOf("Details", "Items", "Timeline")
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(poId) {
        viewModel.loadPOById(poId)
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
            selectedPO?.let { po ->
                if (po.status in listOf(POStatus.DRAFT, POStatus.PENDING_APPROVAL, POStatus.APPROVED, POStatus.SENT)) {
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
                            when (po.status) {
                                POStatus.DRAFT -> {
                                    OutlinedButton(
                                        onClick = { showCancelDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Delete")
                                    }
                                    Button(
                                        onClick = { viewModel.sendPOToVendor(po.poId) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Send PO")
                                    }
                                }
                                POStatus.PENDING_APPROVAL -> {
                                    OutlinedButton(
                                        onClick = { showCancelDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reject")
                                    }
                                    Button(
                                        onClick = { viewModel.approvePO(po.poId) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve")
                                    }
                                }
                                POStatus.APPROVED, POStatus.SENT, POStatus.PARTIAL -> {
                                    OutlinedButton(
                                        onClick = { showCancelDialog = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel")
                                    }
                                    Button(
                                        onClick = {
                                            context.startActivity(
                                                Intent(context, RecordReceiptScreen::class.java).apply {
                                                    putExtra("poId", po.poId)
                                                }
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                                    ) {
                                        Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Receive")
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        selectedPO?.let { po ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Header Card
                item {
                    PODetailHeader(po)
                }

                // Tab Row
                item {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) }
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Details Tab
                        item {
                            POInfoSection(po)
                        }
                    }
                    1 -> {
                        // Items Tab
                        item {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Line Items", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("${po.lineItems.size} items", color = Color.Gray)
                                }
                            }
                        }

                        items(po.lineItems) { item ->
                            POLineItemCard(item)
                        }

                        item {
                            POTotalSection(po)
                        }
                    }
                    2 -> {
                        // Timeline Tab
                        item {
                            if (poTimeline.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No timeline data available", color = Color.Gray)
                                }
                            }
                        }

                        items(poTimeline) { event ->
                            POTimelineItem(event)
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
                Text("Purchase order not found", color = Color.Gray)
            }
        }
    }

    // Cancel Dialog
    var cancelReason by remember { mutableStateOf("") }
    if (showCancelDialog && selectedPO != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Purchase Order?") },
            text = {
                Column {
                    Text("Are you sure you want to cancel ${selectedPO!!.poNumber}? This action cannot be undone.")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelPO(selectedPO!!.poId, cancelReason)
                        showCancelDialog = false
                        cancelReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                ) {
                    Text("Cancel PO")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep PO")
                }
            }
        )
    }
}

@Composable
fun PODetailHeader(po: PurchaseOrderModel) {
    val isOverdue = po.expectedDelivery < System.currentTimeMillis() && 
                   po.status in listOf(POStatus.SENT, POStatus.PARTIAL, POStatus.APPROVED)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blue)
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(po.poNumber, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White)
                Text(po.vendorName, color = Color.White.copy(alpha = 0.8f))
            }
            POStatusChipLarge(po.status)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Total Amount", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                Text(formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Expected Delivery", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isOverdue) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        formatDate(po.expectedDelivery),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (isOverdue) Color(0xFFFFB300) else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun POStatusChipLarge(status: POStatus) {
    val (color, bgColor) = when (status) {
        POStatus.DRAFT -> Color.Gray to Color.White.copy(alpha = 0.2f)
        POStatus.PENDING_APPROVAL -> Color(0xFFFF9800) to Color.White.copy(alpha = 0.2f)
        POStatus.APPROVED -> Color(0xFF2196F3) to Color.White.copy(alpha = 0.2f)
        POStatus.SENT -> Color(0xFF9C27B0) to Color.White.copy(alpha = 0.2f)
        POStatus.PARTIAL -> Color(0xFF00BCD4) to Color.White.copy(alpha = 0.2f)
        POStatus.RECEIVED -> Color(0xFF4CAF50) to Color.White.copy(alpha = 0.2f)
        POStatus.CANCELLED -> Color(0xFFF44336) to Color.White.copy(alpha = 0.2f)
        POStatus.CLOSED -> Color(0xFF607D8B) to Color.White.copy(alpha = 0.2f)
    }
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
fun POInfoSection(po: PurchaseOrderModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Vendor Info Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Vendor Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                POInfoRow(Icons.Default.Business, "Vendor", po.vendorName)
                POInfoRow(Icons.Default.Tag, "Vendor ID", po.vendorId)
            }
        }

        // Order Info Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Order Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                POInfoRow(Icons.Default.CalendarToday, "Created", formatDateTime(po.createdAt))
                POInfoRow(Icons.Default.LocalShipping, "Expected Delivery", formatDate(po.expectedDelivery))
                POInfoRow(Icons.Default.Inventory, "Items", "${po.lineItems.size} items")
                POInfoRow(Icons.Default.Numbers, "Total Quantity", "${po.lineItems.sumOf { it.quantity }}")
            }
        }

        // Amount Breakdown Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Amount Breakdown", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtotal", color = Color.Gray)
                    Text(formatCurrency(po.subtotal))
                }
                if (po.discountAmount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Discount", color = Color.Gray)
                        Text("-${formatCurrency(po.discountAmount)}", color = Color(0xFF4CAF50))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tax", color = Color.Gray)
                    Text(formatCurrency(po.taxAmount))
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Blue)
                }
            }
        }

        // Notes Card
        if (po.notes.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(po.notes, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun POInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.sp, color = Color.Gray)
            Text(value, fontSize = 14.sp)
        }
    }
}

@Composable
fun POLineItemCard(item: POLineItem) {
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
                    Text("SKU: ${item.itemId}", fontSize = 11.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatCurrency(item.total), fontWeight = FontWeight.Bold, color = Blue)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Quantity", fontSize = 11.sp, color = Color.Gray)
                    Text("${item.quantity}", fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Unit Price", fontSize = 11.sp, color = Color.Gray)
                    Text(formatCurrency(item.unitPrice), fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Received", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        "${item.receivedQuantity}/${item.quantity}",
                        fontWeight = FontWeight.Medium,
                        color = if (item.receivedQuantity >= item.quantity) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                }
            }
        }
    }
}

@Composable
fun POTotalSection(po: PurchaseOrderModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Subtotal")
                Text(formatCurrency(po.subtotal))
            }
            if (po.discountAmount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Discount")
                    Text("-${formatCurrency(po.discountAmount)}", color = Color(0xFF4CAF50))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tax (13%)")
                Text(formatCurrency(po.taxAmount))
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Grand Total", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Blue)
            }
        }
    }
}

@Composable
fun POTimelineItem(event: POStatusTimeline) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Timeline indicator
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Blue)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(48.dp)
                    .background(Blue.copy(alpha = 0.3f))
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        // Event content
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        event.status.name.replace("_", " "),
                        fontWeight = FontWeight.Bold,
                        color = Blue
                    )
                    Text(
                        formatDateTime(event.timestamp),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                if (event.notes.isNotEmpty()) {
                    Text(event.notes, fontSize = 13.sp, color = Color.Gray)
                }
                Text("By: ${event.user}", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

private fun formatCurrency(amount: Double): String {
    return "Rs. ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}

private fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
}
