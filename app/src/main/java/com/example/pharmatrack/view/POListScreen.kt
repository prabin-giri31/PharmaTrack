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

class POListScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Purchase Orders"
                ) {
                    POListContent()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun POListContent(viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val isLoading by viewModel.isLoading.collectAsState()
    val filteredPOs by viewModel.filteredPOs.collectAsState()
    val poSummary by viewModel.poSummary.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedStatus by viewModel.poStatusFilter.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { viewModel.loadPurchaseOrders() }
    )

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { context.startActivity(Intent(context, CreatePOScreen::class.java)) },
                containerColor = Blue
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create PO", tint = Color.White)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pullRefresh(pullRefreshState)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Summary Row
                LazyRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        POStatusFilterChip(
                            label = "All",
                            count = (poSummary?.draftPOs ?: 0) + (poSummary?.sentPOs ?: 0) + 
                                   (poSummary?.partialPOs ?: 0) + (poSummary?.receivedPOs ?: 0),
                            selected = selectedStatus == null,
                            onClick = { viewModel.setPOStatusFilter(null) }
                        )
                    }
                    item {
                        POStatusFilterChip(
                            label = "Draft",
                            count = poSummary?.draftPOs ?: 0,
                            color = Color.Gray,
                            selected = selectedStatus == POStatus.DRAFT,
                            onClick = { viewModel.setPOStatusFilter(POStatus.DRAFT) }
                        )
                    }
                    item {
                        POStatusFilterChip(
                            label = "Sent",
                            count = poSummary?.sentPOs ?: 0,
                            color = Color(0xFF9C27B0),
                            selected = selectedStatus == POStatus.SENT,
                            onClick = { viewModel.setPOStatusFilter(POStatus.SENT) }
                        )
                    }
                    item {
                        POStatusFilterChip(
                            label = "Partial",
                            count = poSummary?.partialPOs ?: 0,
                            color = Color(0xFF00BCD4),
                            selected = selectedStatus == POStatus.PARTIAL,
                            onClick = { viewModel.setPOStatusFilter(POStatus.PARTIAL) }
                        )
                    }
                    item {
                        POStatusFilterChip(
                            label = "Received",
                            count = poSummary?.receivedPOs ?: 0,
                            color = Color(0xFF4CAF50),
                            selected = selectedStatus == POStatus.RECEIVED,
                            onClick = { viewModel.setPOStatusFilter(POStatus.RECEIVED) }
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setPOSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search by PO#, vendor...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setPOSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // PO List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredPOs) { po ->
                        POListCard(
                            po = po,
                            onClick = {
                                val intent = Intent(context, PODetailScreen::class.java)
                                intent.putExtra("poId", po.poId)
                                context.startActivity(intent)
                            }
                        )
                    }

                    if (filteredPOs.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No purchase orders found", color = Color.Gray)
                                    TextButton(onClick = {
                                        context.startActivity(Intent(context, CreatePOScreen::class.java))
                                    }) {
                                        Text("Create New PO")
                                    }
                                }
                            }
                        }
                    }
                }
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
fun POStatusFilterChip(
    label: String,
    count: Int,
    color: Color = Blue,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "($count)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.15f),
            selectedLabelColor = color
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = color
        )
    )
}

@Composable
fun POListCard(po: PurchaseOrderModel, onClick: () -> Unit) {
    val isOverdue = po.expectedDelivery < System.currentTimeMillis() && 
                   po.status in listOf(POStatus.SENT, POStatus.PARTIAL, POStatus.APPROVED)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Blue.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(po.poNumber, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Blue)
                        Text(po.vendorName, fontSize = 13.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                POStatusChip(po.status)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Details Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Items", fontSize = 11.sp, color = Color.Gray)
                    Text("${po.lineItems.size} items", fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Created", fontSize = 11.sp, color = Color.Gray)
                    Text(formatDate(po.createdAt), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Expected", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        formatDate(po.expectedDelivery),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (isOverdue) Color(0xFFF44336) else Color.Unspecified
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOverdue) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0xFFFFF3E0), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Overdue", fontSize = 11.sp, color = Color(0xFFE65100))
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Text(
                    formatCurrency(po.totalAmount),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Blue
                )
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
