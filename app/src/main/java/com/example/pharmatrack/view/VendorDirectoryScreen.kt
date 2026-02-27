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

class VendorDirectoryScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "Purchase",
                    title = "Vendor Directory"
                ) {
                    VendorDirectoryContent()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun VendorDirectoryContent(viewModel: PurchaseViewModel = viewModel()) {
    val context = LocalContext.current

    val isLoading by viewModel.isLoading.collectAsState()
    val filteredVendors by viewModel.filteredVendors.collectAsState()
    val vendorSummary by viewModel.vendorSummary.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.vendorCategoryFilter.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showInactiveVendors by remember { mutableStateOf(false) }

    val displayedVendors = if (showInactiveVendors) filteredVendors else filteredVendors.filter { it.activeStatus }
    val categories = VendorCategory.values().toList()

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { viewModel.loadVendors() }
    )

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { context.startActivity(Intent(context, AddVendorScreen::class.java)) },
                containerColor = Blue
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Vendor", tint = Color.White)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VendorSummaryChip(
                        label = "Active",
                        count = vendorSummary?.activeVendors ?: 0,
                        color = Color(0xFF4CAF50),
                        selected = !showInactiveVendors,
                        onClick = { showInactiveVendors = false }
                    )
                    VendorSummaryChip(
                        label = "All",
                        count = vendorSummary?.totalVendors ?: 0,
                        color = Blue,
                        selected = showInactiveVendors,
                        onClick = { showInactiveVendors = true }
                    )
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setVendorSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search vendors...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        Row {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setVendorSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                            IconButton(onClick = { showFilterSheet = true }) {
                                Badge(
                                    modifier = Modifier.offset(x = 8.dp, y = (-4).dp),
                                    containerColor = if (selectedCategory != null) Blue else Color.Transparent
                                ) {
                                    if (selectedCategory != null) Text("1", color = Color.White, fontSize = 10.sp)
                                }
                                Icon(Icons.Default.FilterList, contentDescription = "Filter")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Category Filter Chips
                if (selectedCategory != null) {
                    LazyRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = true,
                                onClick = { viewModel.setVendorCategoryFilter(null) },
                                label = { Text(selectedCategory!!.name.replace("_", " ")) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }

                // Vendor List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedVendors) { vendor ->
                        VendorListCard(
                            vendor = vendor,
                            onClick = {
                                val intent = Intent(context, VendorProfileScreen::class.java)
                                intent.putExtra("vendorId", vendor.vendorId)
                                context.startActivity(intent)
                            }
                        )
                    }

                    if (displayedVendors.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.SearchOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No vendors found", color = Color.Gray)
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

    // Filter Bottom Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Filter by Category", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(16.dp))

                categories.forEach { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setVendorCategoryFilter(category)
                                showFilterSheet = false
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(category.name.replace("_", " "))
                        if (selectedCategory == category) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Blue)
                        }
                    }
                    if (category != categories.last()) {
                        HorizontalDivider()
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = {
                        viewModel.setVendorCategoryFilter(null)
                        showFilterSheet = false
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Clear Filter")
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun VendorSummaryChip(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) color.copy(alpha = 0.1f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) color else Color.Gray.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 13.sp, color = if (selected) color else Color.Gray)
            Text(
                "($count)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) color else Color.Gray
            )
        }
    }
}

@Composable
fun VendorListCard(vendor: VendorModel, onClick: () -> Unit) {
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
            // Avatar
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    vendor.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Blue
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        vendor.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!vendor.activeStatus) {
                        Text(
                            "Inactive",
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier
                                .background(Color.Gray, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    vendor.category.name.replace("_", " "),
                    fontSize = 12.sp,
                    color = Blue
                )

                Text(
                    vendor.contactPerson,
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Rating
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            String.format("%.1f", vendor.rating),
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    // Orders
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "${vendor.totalOrders} orders",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    // Payment Terms
                    Text(
                        vendor.paymentTerms.name.replace("_", " "),
                        fontSize = 10.sp,
                        color = Color.Gray,
                        modifier = Modifier
                            .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}
