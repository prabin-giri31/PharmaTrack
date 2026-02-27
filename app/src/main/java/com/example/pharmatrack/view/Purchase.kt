package com.example.pharmatrack.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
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

class Purchase : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Purchase"
                ) {
                    PurchaseDashboardScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun PurchaseDashboardScreen(viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    val vendorSummary by viewModel.vendorSummary.collectAsState()
    val poSummary by viewModel.poSummary.collectAsState()
    val receiveSummary by viewModel.receiveSummary.collectAsState()

    val purchaseOrders by viewModel.purchaseOrders.collectAsState()
    val purchaseReceives by viewModel.purchaseReceives.collectAsState()
    val vendors by viewModel.vendors.collectAsState()

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { viewModel.loadAllData() }
    )

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Gray
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pullRefresh(pullRefreshState)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Actions
                item {
                    Text(
                        "Quick Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            QuickActionCard(
                                icon = Icons.Default.Add,
                                title = "New PO",
                                color = Blue,
                                onClick = { context.startActivity(Intent(context, CreatePOScreen::class.java)) }
                            )
                        }
                        item {
                            QuickActionCard(
                                icon = Icons.Default.LocalShipping,
                                title = "Record Receipt",
                                color = Color(0xFF4CAF50),
                                onClick = { context.startActivity(Intent(context, RecordReceiptScreen::class.java)) }
                            )
                        }
                        item {
                            QuickActionCard(
                                icon = Icons.Default.PersonAdd,
                                title = "Add Vendor",
                                color = Color(0xFF9C27B0),
                                onClick = { context.startActivity(Intent(context, AddVendorScreen::class.java)) }
                            )
                        }
                    }
                }

                // Summary Cards Row 1
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PurchaseSummaryCard(
                            title = "Active Vendors",
                            value = "${vendorSummary?.activeVendors ?: 0}",
                            subtitle = "of ${vendorSummary?.totalVendors ?: 0} total",
                            icon = Icons.Default.People,
                            color = Blue,
                            modifier = Modifier.weight(1f),
                            onClick = { context.startActivity(Intent(context, VendorDirectoryScreen::class.java)) }
                        )
                        PurchaseSummaryCard(
                            title = "Pending POs",
                            value = "${(poSummary?.sentPOs ?: 0) + (poSummary?.partialPOs ?: 0)}",
                            subtitle = formatCurrency(poSummary?.pendingValue ?: 0.0),
                            icon = Icons.Default.ShoppingCart,
                            color = Color(0xFFFF9800),
                            modifier = Modifier.weight(1f),
                            onClick = { context.startActivity(Intent(context, POListScreen::class.java)) }
                        )
                    }
                }

                // Summary Cards Row 2
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PurchaseSummaryCard(
                            title = "To Receive",
                            value = "${receiveSummary?.pendingReceives ?: 0}",
                            subtitle = "pending receipts",
                            icon = Icons.Default.Inbox,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.weight(1f),
                            onClick = { context.startActivity(Intent(context, ReceiveListScreen::class.java)) }
                        )
                        PurchaseSummaryCard(
                            title = "Overdue",
                            value = "${poSummary?.overdueDeliveries ?: 0}",
                            subtitle = "late deliveries",
                            icon = Icons.Default.Warning,
                            color = Color(0xFFF44336),
                            modifier = Modifier.weight(1f),
                            onClick = { }
                        )
                    }
                }

                // Module Navigation
                item {
                    Text(
                        "Purchase Modules",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                item {
                    ModuleNavigationCard(
                        icon = Icons.Default.People,
                        title = "Vendor Directory",
                        description = "Manage suppliers, view profiles and performance",
                        stats = listOf(
                            "${vendorSummary?.activeVendors ?: 0} active",
                            "${vendorSummary?.inactiveVendors ?: 0} inactive"
                        ),
                        onClick = { context.startActivity(Intent(context, VendorDirectoryScreen::class.java)) }
                    )
                }

                item {
                    ModuleNavigationCard(
                        icon = Icons.Default.Description,
                        title = "Purchase Orders",
                        description = "Create, track, and manage purchase orders",
                        stats = listOf(
                            "${poSummary?.draftPOs ?: 0} drafts",
                            "${poSummary?.sentPOs ?: 0} sent",
                            "${poSummary?.partialPOs ?: 0} partial"
                        ),
                        onClick = { context.startActivity(Intent(context, POListScreen::class.java)) }
                    )
                }

                item {
                    ModuleNavigationCard(
                        icon = Icons.Default.Inventory,
                        title = "Goods Receipt",
                        description = "Record and confirm deliveries",
                        stats = listOf(
                            "${receiveSummary?.pendingReceives ?: 0} pending",
                            "${receiveSummary?.pendingConfirmation ?: 0} to confirm"
                        ),
                        onClick = { context.startActivity(Intent(context, ReceiveListScreen::class.java)) }
                    )
                }

                // Recent Purchase Orders
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Recent Purchase Orders",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        TextButton(onClick = {
                            context.startActivity(Intent(context, POListScreen::class.java))
                        }) {
                            Text("View All")
                        }
                    }
                }

                items(purchaseOrders.take(3)) { po ->
                    RecentPOCard(
                        po = po,
                        onClick = { /* Navigate to PO detail */ }
                    )
                }

                // Pending Receipts
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pending Receipts",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        TextButton(onClick = {
                            context.startActivity(Intent(context, ReceiveListScreen::class.java))
                        }) {
                            Text("View All")
                        }
                    }
                }

                items(purchaseReceives.filter { it.status in listOf(ReceiveStatus.PENDING, ReceiveStatus.PARTIAL) }.take(3)) { receive ->
                    PendingReceiveCard(
                        receive = receive,
                        onClick = { /* Navigate to receive detail */ }
                    )
                }

                // Top Vendors
                item {
                    Text(
                        "Top Vendors",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(vendors.filter { it.activeStatus }.sortedByDescending { it.rating }.take(5)) { vendor ->
                            TopVendorCard(
                                vendor = vendor,
                                onClick = { /* Navigate to vendor profile */ }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            PullRefreshIndicator(
                refreshing = isLoading,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
fun QuickActionCard(
    icon: ImageVector,
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(100.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun PurchaseSummaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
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
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text(title, fontSize = 13.sp, color = Color.Gray)
            Text(subtitle, fontSize = 11.sp, color = color)
        }
    }
}

@Composable
fun ModuleNavigationCard(
    icon: ImageVector,
    title: String,
    description: String,
    stats: List<String>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(description, fontSize = 12.sp, color = Color.Gray, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.forEach { stat ->
                        Text(
                            stat,
                            fontSize = 10.sp,
                            color = Blue,
                            modifier = Modifier
                                .background(Blue.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}

@Composable
fun RecentPOCard(po: PurchaseOrderModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    Text(po.poNumber, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Blue)
                    POStatusChip(po.status)
                }
                Text(po.vendorName, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Expected: ${formatDate(po.expectedDelivery)}",
                    fontSize = 11.sp,
                    color = if (po.expectedDelivery < System.currentTimeMillis() && po.status in listOf(POStatus.SENT, POStatus.PARTIAL))
                        Color(0xFFF44336) else Color.Gray
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold)
                Text("${po.lineItems.size} items", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
fun POStatusChip(status: POStatus) {
    val (color, bgColor) = when (status) {
        POStatus.DRAFT -> Color.Gray to Color(0x20808080)
        POStatus.PENDING_APPROVAL -> Color(0xFFFF9800) to Color(0x20FF9800)
        POStatus.APPROVED -> Color(0xFF2196F3) to Color(0x202196F3)
        POStatus.SENT -> Color(0xFF9C27B0) to Color(0x209C27B0)
        POStatus.PARTIAL -> Color(0xFF00BCD4) to Color(0x2000BCD4)
        POStatus.RECEIVED -> Color(0xFF4CAF50) to Color(0x204CAF50)
        POStatus.CANCELLED -> Color(0xFFF44336) to Color(0x20F44336)
        POStatus.CLOSED -> Color(0xFF607D8B) to Color(0x20607D8B)
    }
    Text(
        status.name.replace("_", " "),
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
fun PendingReceiveCard(receive: PurchaseReceiveModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color(0xFF4CAF50))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(receive.poNumber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(receive.vendorName, fontSize = 12.sp, color = Color.Gray)
            }
            Column(horizontalAlignment = Alignment.End) {
                ReceiveStatusChip(receive.status)
                Text(
                    "${receive.totalReceived}/${receive.totalOrdered}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun ReceiveStatusChip(status: ReceiveStatus) {
    val (color, bgColor) = when (status) {
        ReceiveStatus.PENDING -> Color(0xFFFF9800) to Color(0x20FF9800)
        ReceiveStatus.PARTIAL -> Color(0xFF2196F3) to Color(0x202196F3)
        ReceiveStatus.COMPLETE -> Color(0xFF4CAF50) to Color(0x204CAF50)
        ReceiveStatus.CONFIRMED -> Color(0xFF607D8B) to Color(0x20607D8B)
        ReceiveStatus.DISCREPANCY_REPORTED -> Color(0xFFF44336) to Color(0x20F44336)
    }
    Text(
        status.name.replace("_", " "),
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
fun TopVendorCard(vendor: VendorModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    vendor.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = Blue
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                vendor.name,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    String.format("%.1f", vendor.rating),
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
            Text(
                "${vendor.totalOrders} orders",
                fontSize = 10.sp,
                color = Color.Gray
            )
        }
    }
}

private fun formatCurrency(amount: Double): String {
    return "Rs. ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}
