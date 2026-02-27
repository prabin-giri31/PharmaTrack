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

class ReceiveListScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Goods Receipt"
                ) {
                    ReceiveListContent()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun ReceiveListContent(viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val isLoading by viewModel.isLoading.collectAsState()
    val filteredReceives by viewModel.filteredReceives.collectAsState()
    val receiveSummary by viewModel.receiveSummary.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedStatus by viewModel.receiveStatusFilter.collectAsState()

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { viewModel.loadPurchaseReceives() }
    )

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { context.startActivity(Intent(context, RecordReceiptScreen::class.java)) },
                containerColor = Color(0xFF4CAF50)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Record Receipt", tint = Color.White)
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
                // Summary Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReceiveSummaryCard(
                        title = "Pending",
                        count = receiveSummary?.pendingReceives ?: 0,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f)
                    )
                    ReceiveSummaryCard(
                        title = "To Confirm",
                        count = receiveSummary?.pendingConfirmation ?: 0,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.weight(1f)
                    )
                    ReceiveSummaryCard(
                        title = "Discrepancy",
                        count = receiveSummary?.withDiscrepancies ?: 0,
                        color = Color(0xFFF44336),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Status Filter Chips
                LazyRow(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ReceiveStatusFilterChip(
                            label = "All",
                            selected = selectedStatus == null,
                            onClick = { viewModel.setReceiveStatusFilter(null) }
                        )
                    }
                    item {
                        ReceiveStatusFilterChip(
                            label = "Pending",
                            color = Color(0xFFFF9800),
                            selected = selectedStatus == ReceiveStatus.PENDING,
                            onClick = { viewModel.setReceiveStatusFilter(ReceiveStatus.PENDING) }
                        )
                    }
                    item {
                        ReceiveStatusFilterChip(
                            label = "Partial",
                            color = Color(0xFF2196F3),
                            selected = selectedStatus == ReceiveStatus.PARTIAL,
                            onClick = { viewModel.setReceiveStatusFilter(ReceiveStatus.PARTIAL) }
                        )
                    }
                    item {
                        ReceiveStatusFilterChip(
                            label = "Complete",
                            color = Color(0xFF4CAF50),
                            selected = selectedStatus == ReceiveStatus.COMPLETE,
                            onClick = { viewModel.setReceiveStatusFilter(ReceiveStatus.COMPLETE) }
                        )
                    }
                    item {
                        ReceiveStatusFilterChip(
                            label = "Confirmed",
                            color = Color(0xFF607D8B),
                            selected = selectedStatus == ReceiveStatus.CONFIRMED,
                            onClick = { viewModel.setReceiveStatusFilter(ReceiveStatus.CONFIRMED) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setReceiveSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search by PO#, vendor...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setReceiveSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Receive List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredReceives) { receive ->
                        ReceiveListCard(
                            receive = receive,
                            onClick = {
                                val intent = Intent(context, ReceiveDetailScreen::class.java)
                                intent.putExtra("receiveId", receive.receiveId)
                                context.startActivity(intent)
                            }
                        )
                    }

                    if (filteredReceives.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.Inventory,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No receipts found", color = Color.Gray)
                                    TextButton(onClick = {
                                        context.startActivity(Intent(context, RecordReceiptScreen::class.java))
                                    }) {
                                        Text("Record New Receipt")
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
fun ReceiveSummaryCard(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "$count",
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = color
            )
            Text(
                title,
                fontSize = 12.sp,
                color = color
            )
        }
    }
}

@Composable
fun ReceiveStatusFilterChip(
    label: String,
    color: Color = Blue,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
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
fun ReceiveListCard(receive: PurchaseReceiveModel, onClick: () -> Unit) {
    val progressPercent = if (receive.totalOrdered > 0) {
        (receive.totalReceived.toFloat() / receive.totalOrdered.toFloat()) * 100
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(receive.receiveNumber, fontWeight = FontWeight.Bold, color = Blue)
                        Text(receive.poNumber, fontSize = 12.sp, color = Color.Gray)
                    }
                }
                ReceiveStatusChip(receive.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Vendor & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(receive.vendorName, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(formatDate(receive.receivedDate), fontSize = 12.sp, color = Color.Gray)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progress", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        "${receive.totalReceived}/${receive.totalOrdered} items (${String.format("%.0f", progressPercent)}%)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = when {
                        progressPercent >= 100 -> Color(0xFF4CAF50)
                        progressPercent >= 50 -> Color(0xFF2196F3)
                        else -> Color(0xFFFF9800)
                    },
                    trackColor = Color.Gray.copy(alpha = 0.2f)
                )
            }

            // Discrepancy indicator
            if (receive.status == ReceiveStatus.DISCREPANCY_REPORTED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3E0), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Discrepancy reported - action required",
                        fontSize = 12.sp,
                        color = Color(0xFFE65100)
                    )
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
}
