package com.example.pharmatrack.view

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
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

class VendorProfileScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vendorId = intent.getStringExtra("vendorId") ?: ""
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Vendor Profile"
                ) {
                    VendorProfileContent(vendorId = vendorId)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorProfileContent(vendorId: String, viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val selectedVendor by viewModel.selectedVendor.collectAsState()
    val vendorOrders by viewModel.vendorOrders.collectAsState()
    val vendorPerformance by viewModel.vendorPerformance.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    val tabs = listOf("Info", "Orders", "Performance")
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vendorId) {
        viewModel.loadVendorById(vendorId)
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        selectedVendor?.let { vendor ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Vendor Header
                item {
                    VendorProfileHeader(
                        vendor = vendor,
                        onCall = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${vendor.phone}"))
                            context.startActivity(intent)
                        },
                        onEmail = {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${vendor.email}"))
                            context.startActivity(intent)
                        },
                        onEdit = { showEditSheet = true },
                        onDeactivate = { showDeactivateDialog = true }
                    )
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
                        // Info Tab
                        item {
                            VendorInfoSection(vendor)
                        }
                    }
                    1 -> {
                        // Orders Tab
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Purchase Orders", fontWeight = FontWeight.Bold)
                                TextButton(onClick = {
                                    context.startActivity(Intent(context, CreatePOScreen::class.java).apply {
                                        putExtra("vendorId", vendor.vendorId)
                                    })
                                }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("New PO")
                                }
                            }
                        }

                        if (vendorOrders.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Inbox, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                                        Text("No orders yet", color = Color.Gray)
                                    }
                                }
                            }
                        } else {
                            items(vendorOrders) { order ->
                                VendorOrderItem(order)
                            }
                        }
                    }
                    2 -> {
                        // Performance Tab
                        item {
                            vendorPerformance?.let { perf ->
                                VendorPerformanceSection(perf)
                            } ?: Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No performance data available", color = Color.Gray)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(32.dp)) }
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
                Text("Vendor not found", color = Color.Gray)
            }
        }
    }

    // Deactivate Dialog
    if (showDeactivateDialog && selectedVendor != null) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Deactivate Vendor?") },
            text = {
                Column {
                    Text("Are you sure you want to deactivate ${selectedVendor!!.name}?")
                    if (vendorOrders.any { it.status in listOf(POStatus.SENT, POStatus.PARTIAL, POStatus.APPROVED) }) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFFF3E0), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFF9800))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "This vendor has open purchase orders!",
                                color = Color(0xFFE65100),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deactivateVendor(selectedVendor!!.vendorId)
                        showDeactivateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                ) {
                    Text("Deactivate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Bottom Sheet
    if (showEditSheet && selectedVendor != null) {
        ModalBottomSheet(onDismissRequest = { showEditSheet = false }) {
            VendorEditSheet(
                vendor = selectedVendor!!,
                onSave = { updated ->
                    viewModel.updateVendor(updated)
                    showEditSheet = false
                },
                onCancel = { showEditSheet = false }
            )
        }
    }
}

@Composable
fun VendorProfileHeader(
    vendor: VendorModel,
    onCall: () -> Unit,
    onEmail: () -> Unit,
    onEdit: () -> Unit,
    onDeactivate: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Blue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Text(
                vendor.name.take(2).uppercase(),
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Blue
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                vendor.name,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White
            )
            if (!vendor.activeStatus) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Inactive",
                    fontSize = 11.sp,
                    color = Color.White,
                    modifier = Modifier
                        .background(Color.Red.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Text(
            vendor.category.name.replace("_", " "),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Rating
        Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(5) { index ->
                Icon(
                    if (index < vendor.rating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                " (${String.format("%.1f", vendor.rating)})",
                color = Color.White,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Action buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VendorActionButton(icon = Icons.Default.Call, label = "Call", onClick = onCall)
            VendorActionButton(icon = Icons.Default.Email, label = "Email", onClick = onEmail)
            VendorActionButton(icon = Icons.Default.Edit, label = "Edit", onClick = onEdit)
            VendorActionButton(
                icon = if (vendor.activeStatus) Icons.Default.Block else Icons.Default.CheckCircle,
                label = if (vendor.activeStatus) "Deactivate" else "Activate",
                onClick = onDeactivate
            )
        }
    }
}

@Composable
fun VendorActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(label, fontSize = 10.sp, color = Color.White)
    }
}

@Composable
fun VendorInfoSection(vendor: VendorModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Contact Info Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Contact Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))

                VendorInfoRow(Icons.Default.Person, "Contact Person", vendor.contactPerson)
                VendorInfoRow(Icons.Default.Phone, "Phone", vendor.phone)
                VendorInfoRow(Icons.Default.Email, "Email", vendor.email)
                VendorInfoRow(Icons.Default.LocationOn, "Address", vendor.address)
            }
        }

        // Business Info Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Business Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))

                VendorInfoRow(Icons.Default.Payment, "Payment Terms", vendor.paymentTerms.name.replace("_", " "))
                VendorInfoRow(Icons.Default.ShoppingCart, "Total Orders", "${vendor.totalOrders}")
            }
        }

        // Notes Card
        if (vendor.notes.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Notes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(vendor.notes, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun VendorInfoRow(icon: ImageVector, label: String, value: String) {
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
fun VendorOrderItem(order: PurchaseOrderModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(order.poNumber, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Blue)
                    POStatusChip(order.status)
                }
                Text(formatDate(order.createdAt), fontSize = 12.sp, color = Color.Gray)
                Text("${order.lineItems.size} items", fontSize = 11.sp, color = Color.Gray)
            }
            Text(
                formatCurrency(order.totalAmount),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun VendorPerformanceSection(performance: VendorPerformance) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Metrics Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PerformanceMetricCard(
                title = "On-Time",
                value = "${performance.onTimeDeliveryRate.toInt()}%",
                color = if (performance.onTimeDeliveryRate >= 80) Color(0xFF4CAF50) else Color(0xFFFF9800),
                modifier = Modifier.weight(1f)
            )
            PerformanceMetricCard(
                title = "Quality",
                value = "${performance.qualityRating.toInt()}%",
                color = if (performance.qualityRating >= 90.0) Color(0xFF4CAF50) else Color(0xFFFF9800),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PerformanceMetricCard(
                title = "Avg Delivery",
                value = "${performance.averageDeliveryDays.toInt()} days",
                color = Blue,
                modifier = Modifier.weight(1f)
            )
            PerformanceMetricCard(
                title = "Completed",
                value = "${performance.completedOrders}",
                color = Color(0xFF4CAF50),
                modifier = Modifier.weight(1f)
            )
        }

        // Business Metrics Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Business Summary", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Orders", fontSize = 12.sp, color = Color.Gray)
                        Text("${performance.totalOrders}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Total Value", fontSize = 12.sp, color = Color.Gray)
                        Text(formatCurrency(performance.totalOrderValue), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Blue)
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
                        Text("Avg Order Value", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            formatCurrency(performance.averageOrderValue),
                            fontWeight = FontWeight.Bold,
                            color = Blue
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Last Order", fontSize = 12.sp, color = Color.Gray)
                        Text(performance.lastOrderDate?.let { formatDate(it) } ?: "N/A", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun PerformanceMetricCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = color)
            Text(title, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorEditSheet(
    vendor: VendorModel,
    onSave: (VendorModel) -> Unit,
    onCancel: () -> Unit
) {
    var contactPerson by remember { mutableStateOf(vendor.contactPerson) }
    var phone by remember { mutableStateOf(vendor.phone) }
    var email by remember { mutableStateOf(vendor.email) }
    var address by remember { mutableStateOf(vendor.address) }
    var notes by remember { mutableStateOf(vendor.notes) }
    var selectedPaymentTerms by remember { mutableStateOf(vendor.paymentTerms) }
    var expandedDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Edit Vendor", fontWeight = FontWeight.Bold, fontSize = 18.sp)

        OutlinedTextField(
            value = contactPerson,
            onValueChange = { contactPerson = it },
            label = { Text("Contact Person") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Address") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
        )

        ExposedDropdownMenuBox(
            expanded = expandedDropdown,
            onExpandedChange = { expandedDropdown = it }
        ) {
            OutlinedTextField(
                value = selectedPaymentTerms.name.replace("_", " "),
                onValueChange = {},
                readOnly = true,
                label = { Text("Payment Terms") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedDropdown,
                onDismissRequest = { expandedDropdown = false }
            ) {
                PaymentTerms.values().forEach { term ->
                    DropdownMenuItem(
                        text = { Text(term.name.replace("_", " ")) },
                        onClick = {
                            selectedPaymentTerms = term
                            expandedDropdown = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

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
                    onSave(
                        vendor.copy(
                            contactPerson = contactPerson,
                            phone = phone,
                            email = email,
                            address = address,
                            notes = notes,
                            paymentTerms = selectedPaymentTerms,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Save")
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
