package com.example.pharmatrack.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.model.*
import com.pharmatrack.shared.models.MovementType
import com.pharmatrack.shared.models.StockMovement
import com.example.pharmatrack.repository.InventoryRepoImpl
import com.example.pharmatrack.ui.theme.Black
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Gray
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class Inventory : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InventoryBody()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun InventoryBody() {
    val viewModel = remember { InventoryViewModel(InventoryRepoImpl()) }

    val inventory by viewModel.inventory.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val movements by viewModel.movements.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val stockFilter by viewModel.stockFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    var showItemDetail by remember { mutableStateOf<InventoryModel?>(null) }
    var showReorderDialog by remember { mutableStateOf<InventoryModel?>(null) }
    var showAdjustDialog by remember { mutableStateOf<InventoryModel?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val pullRefreshState = rememberPullRefreshState(isRefreshing, { viewModel.refresh() })

    PharmaTrackShell(
        title = "Inventory",
        currentModule = "Inventory Management"
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Gray)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Tab Row
                TabRow(
                    selectedTabIndex = currentTab.ordinal,
                    containerColor = Whitee,
                    contentColor = Blue,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[currentTab.ordinal]),
                            color = Blue
                        )
                    }
                ) {
                    Tab(
                        selected = currentTab == InventoryTab.OVERVIEW,
                        onClick = { viewModel.setCurrentTab(InventoryTab.OVERVIEW) },
                        text = { Text("Overview", fontWeight = FontWeight.Medium, fontSize = 12.sp) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = currentTab == InventoryTab.STOCK_LEVELS,
                        onClick = { viewModel.setCurrentTab(InventoryTab.STOCK_LEVELS) },
                        text = { Text("Stock", fontWeight = FontWeight.Medium, fontSize = 12.sp) },
                        icon = { Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = currentTab == InventoryTab.REORDER_ALERTS,
                        onClick = { viewModel.setCurrentTab(InventoryTab.REORDER_ALERTS) },
                        text = { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Alerts", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                                if (alerts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Badge(containerColor = Color.Red) {
                                        Text(alerts.size.toString(), fontSize = 10.sp)
                                    }
                                }
                            }
                        },
                        icon = { Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }

                // Content with pull-to-refresh
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pullRefresh(pullRefreshState)
                ) {
                    when (currentTab) {
                        InventoryTab.OVERVIEW -> {
                            InventoryOverviewContent(
                                viewModel = viewModel,
                                isLoading = isLoading,
                                onItemClick = { showItemDetail = it },
                                onViewAllStock = { viewModel.setCurrentTab(InventoryTab.STOCK_LEVELS) },
                                onViewAlerts = { viewModel.setCurrentTab(InventoryTab.REORDER_ALERTS) }
                            )
                        }
                        InventoryTab.STOCK_LEVELS -> {
                            StockLevelsContent(
                                viewModel = viewModel,
                                searchQuery = searchQuery,
                                stockFilter = stockFilter,
                                sortOption = sortOption,
                                isLoading = isLoading,
                                showSortMenu = showSortMenu,
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onFilterChange = { viewModel.setStockFilter(it) },
                                onSortChange = { viewModel.setSortOption(it) },
                                onToggleSortMenu = { showSortMenu = !showSortMenu },
                                onItemClick = { showItemDetail = it },
                                onAdjustStock = { showAdjustDialog = it },
                                onRequestReorder = { showReorderDialog = it }
                            )
                        }
                        InventoryTab.REORDER_ALERTS -> {
                            ReorderAlertsContent(
                                alerts = alerts,
                                isLoading = isLoading,
                                onAcknowledge = { viewModel.acknowledgeAlert(it.id) },
                                onRequestReorder = { alert ->
                                    inventory.find { it.itemId == alert.itemId }?.let {
                                        showReorderDialog = it
                                    }
                                }
                            )
                        }
                    }

                    PullRefreshIndicator(
                        refreshing = isRefreshing,
                        state = pullRefreshState,
                        modifier = Modifier.align(Alignment.TopCenter),
                        contentColor = Blue
                    )
                }
            }

            // Error Snackbar
            error?.let { errorMsg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Dismiss", color = Whitee)
                        }
                    },
                    containerColor = Color.Red.copy(alpha = 0.9f)
                ) {
                    Text(errorMsg)
                }
            }

            // Success Snackbar
            successMessage?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearSuccessMessage() }) {
                            Text("OK", color = Whitee)
                        }
                    },
                    containerColor = Color(0xFF4CAF50)
                ) {
                    Text(msg)
                }
            }
        }
    }

    // Item Detail Dialog
    showItemDetail?.let { item ->
        InventoryItemDetailDialog(
            item = item,
            onDismiss = { showItemDetail = null },
            onAdjustStock = {
                showItemDetail = null
                showAdjustDialog = item
            },
            onRequestReorder = {
                showItemDetail = null
                showReorderDialog = item
            }
        )
    }

    // Adjust Stock Dialog
    showAdjustDialog?.let { item ->
        AdjustStockDialog(
            item = item,
            onDismiss = { showAdjustDialog = null },
            onConfirm = { quantity, reason ->
                viewModel.adjustStock(item.itemId, quantity, reason)
                showAdjustDialog = null
            }
        )
    }

    // Reorder Dialog
    showReorderDialog?.let { item ->
        RequestReorderDialog(
            item = item,
            onDismiss = { showReorderDialog = null },
            onConfirm = { quantity, reason ->
                viewModel.requestReorder(item.itemId, quantity, reason)
                showReorderDialog = null
            }
        )
    }
}

// ==================== OVERVIEW TAB ====================

@Composable
fun InventoryOverviewContent(
    viewModel: InventoryViewModel,
    isLoading: Boolean,
    onItemClick: (InventoryModel) -> Unit,
    onViewAllStock: () -> Unit,
    onViewAlerts: () -> Unit
) {
    val summary = viewModel.calculateSummary()
    val lowStockItems = viewModel.getLowStockItems()
    val recentMovements = viewModel.getRecentMovements()

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Blue)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Cards
            item {
                Text(
                    text = "Dashboard",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Black
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "Total Value",
                        value = formatCurrency(summary.totalStockValue),
                        icon = Icons.Default.ShoppingCart,
                        color = Blue,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Total Items",
                        value = summary.totalItems.toString(),
                        icon = Icons.Default.List,
                        color = Color(0xFF9C27B0),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "Low Stock",
                        value = summary.lowStockCount.toString(),
                        icon = Icons.Default.Warning,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f),
                        onClick = onViewAlerts
                    )
                    SummaryCard(
                        title = "Out of Stock",
                        value = summary.outOfStockCount.toString(),
                        icon = Icons.Default.Close,
                        color = Color.Red,
                        modifier = Modifier.weight(1f),
                        onClick = onViewAlerts
                    )
                }
            }

            // Low Stock Alert Section
            if (lowStockItems.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Low Stock Alert",
                        actionText = "View All",
                        onAction = onViewAlerts
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(lowStockItems.take(5)) { item ->
                            LowStockCard(item = item, onClick = { onItemClick(item) })
                        }
                    }
                }
            }

            // Recent Movements Section
            if (recentMovements.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Stock Movements",
                        actionText = "View All",
                        onAction = onViewAllStock
                    )
                }

                items(recentMovements) { movement ->
                    StockMovementCard(movement = movement)
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Black
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = Black.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun LowStockCard(item: InventoryModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (item.stockOnHand == 0) Color.Red.copy(alpha = 0.1f) else Color(0xFFFF9800).copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.stockOnHand == 0) Icons.Default.Close else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (item.stockOnHand == 0) Color.Red else Color(0xFFFF9800),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Surface(
                    color = if (item.stockOnHand == 0) Color.Red.copy(alpha = 0.1f) else Color(0xFFFF9800).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (item.stockOnHand == 0) "OUT" else "LOW",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.stockOnHand == 0) Color.Red else Color(0xFFFF9800),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.itemName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Stock: ${item.stockOnHand}/${item.minStock} min",
                fontSize = 12.sp,
                color = Black.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun StockMovementCard(movement: StockMovement) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when (movement.movementType) {
                            MovementType.IN -> Color(0xFF4CAF50).copy(alpha = 0.1f)
                            MovementType.OUT -> Color.Red.copy(alpha = 0.1f)
                            else -> Color(0xFFFF9800).copy(alpha = 0.1f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (movement.movementType) {
                        MovementType.IN -> Icons.Default.KeyboardArrowDown
                        MovementType.OUT -> Icons.Default.KeyboardArrowUp
                        else -> Icons.Default.Refresh
                    },
                    contentDescription = null,
                    tint = when (movement.movementType) {
                        MovementType.IN -> Color(0xFF4CAF50)
                        MovementType.OUT -> Color.Red
                        else -> Color(0xFFFF9800)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movement.itemName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Black
                )
                Text(
                    text = movement.reason.ifEmpty { movement.movementType.name },
                    fontSize = 12.sp,
                    color = Black.copy(alpha = 0.6f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (movement.movementType == MovementType.IN) "+" else "-"}${movement.quantity}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (movement.movementType) {
                        MovementType.IN -> Color(0xFF4CAF50)
                        MovementType.OUT -> Color.Red
                        else -> Color(0xFFFF9800)
                    }
                )
                Text(
                    text = formatRelativeTime(movement.timestamp),
                    fontSize = 10.sp,
                    color = Black.copy(alpha = 0.5f)
                )
            }
        }
    }
}

// ==================== STOCK LEVELS TAB ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockLevelsContent(
    viewModel: InventoryViewModel,
    searchQuery: String,
    stockFilter: StockFilter,
    sortOption: StockSortOption,
    isLoading: Boolean,
    showSortMenu: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (StockFilter) -> Unit,
    onSortChange: (StockSortOption) -> Unit,
    onToggleSortMenu: () -> Unit,
    onItemClick: (InventoryModel) -> Unit,
    onAdjustStock: (InventoryModel) -> Unit,
    onRequestReorder: (InventoryModel) -> Unit
) {
    val filteredInventory = viewModel.getFilteredInventory()

    Column(modifier = Modifier.fillMaxSize()) {
        // Search and Filter Bar
        Column(
            modifier = Modifier
                .background(Whitee)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search inventory...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Blue,
                        unfocusedBorderColor = Color.LightGray
                    ),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box {
                    IconButton(onClick = onToggleSortMenu) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Sort")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = onToggleSortMenu
                    ) {
                        Text(
                            "Sort by",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        StockSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (option) {
                                            StockSortOption.NAME_ASC -> "Name (A-Z)"
                                            StockSortOption.NAME_DESC -> "Name (Z-A)"
                                            StockSortOption.STOCK_ASC -> "Stock (Low-High)"
                                            StockSortOption.STOCK_DESC -> "Stock (High-Low)"
                                            StockSortOption.VALUE_ASC -> "Value (Low-High)"
                                            StockSortOption.VALUE_DESC -> "Value (High-Low)"
                                            StockSortOption.LOCATION -> "Location"
                                        }
                                    )
                                },
                                onClick = {
                                    onSortChange(option)
                                    onToggleSortMenu()
                                },
                                leadingIcon = {
                                    if (sortOption == option) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Blue)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StockFilter.entries.toList()) { filter ->
                    FilterChip(
                        selected = stockFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text(
                                when (filter) {
                                    StockFilter.ALL -> "All"
                                    StockFilter.LOW_STOCK -> "Low Stock"
                                    StockFilter.OUT_OF_STOCK -> "Out of Stock"
                                    StockFilter.OVER_STOCK -> "Over Stock"
                                    StockFilter.IN_STOCK -> "In Stock"
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Blue,
                            selectedLabelColor = Whitee
                        )
                    )
                }
            }
        }

        // Stock List
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Blue)
                }
            }
            filteredInventory.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Black.copy(alpha = 0.3f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No items found",
                            color = Black.copy(alpha = 0.5f)
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "${filteredInventory.size} item${if (filteredInventory.size != 1) "s" else ""}",
                            fontSize = 14.sp,
                            color = Black.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(filteredInventory) { item ->
                        StockLevelCard(
                            item = item,
                            onClick = { onItemClick(item) },
                            onAdjust = { onAdjustStock(item) },
                            onReorder = { onRequestReorder(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StockLevelCard(
    item: InventoryModel,
    onClick: () -> Unit,
    onAdjust: () -> Unit,
    onReorder: () -> Unit
) {
    val stockColor = when {
        item.stockOnHand == 0 -> Color.Red
        item.isLowStock -> Color(0xFFFF9800)
        item.isOverStock -> Color(0xFF9C27B0)
        else -> Color(0xFF4CAF50)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.itemName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Black
                    )
                    Text(
                        text = item.category,
                        fontSize = 12.sp,
                        color = Black.copy(alpha = 0.6f)
                    )
                }
                Surface(
                    color = stockColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = when {
                            item.stockOnHand == 0 -> "OUT OF STOCK"
                            item.isLowStock -> "LOW STOCK"
                            item.isOverStock -> "OVER STOCK"
                            else -> "IN STOCK"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = stockColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stock Progress Bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Stock: ${item.stockOnHand}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Black
                    )
                    Text(
                        text = "Max: ${item.maxStock}",
                        fontSize = 12.sp,
                        color = Black.copy(alpha = 0.5f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { item.stockPercentage },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = stockColor,
                    trackColor = stockColor.copy(alpha = 0.1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Info Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Location", fontSize = 10.sp, color = Black.copy(alpha = 0.5f))
                    Text(item.location, fontSize = 12.sp, color = Black)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Value", fontSize = 10.sp, color = Black.copy(alpha = 0.5f))
                    Text(formatCurrency(item.stockValue), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Blue)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAdjust,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Blue)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Adjust", fontSize = 12.sp)
                }
                if (item.isLowStock || item.stockOnHand == 0) {
                    Button(
                        onClick = onReorder,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reorder", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ==================== REORDER ALERTS TAB ====================

@Composable
fun ReorderAlertsContent(
    alerts: List<ReorderAlert>,
    isLoading: Boolean,
    onAcknowledge: (ReorderAlert) -> Unit,
    onRequestReorder: (ReorderAlert) -> Unit
) {
    when {
        isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Blue)
            }
        }
        alerts.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Alerts",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Black
                    )
                    Text(
                        text = "All stock levels are healthy",
                        fontSize = 14.sp,
                        color = Black.copy(alpha = 0.6f)
                    )
                }
            }
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "${alerts.size} alert${if (alerts.size != 1) "s" else ""} requiring attention",
                        fontSize = 14.sp,
                        color = Black.copy(alpha = 0.6f)
                    )
                }
                items(alerts) { alert ->
                    ReorderAlertCard(
                        alert = alert,
                        onAcknowledge = { onAcknowledge(alert) },
                        onReorder = { onRequestReorder(alert) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReorderAlertCard(
    alert: ReorderAlert,
    onAcknowledge: () -> Unit,
    onReorder: () -> Unit
) {
    val priorityColor = when (alert.priority) {
        ReorderPriority.CRITICAL -> Color.Red
        ReorderPriority.HIGH -> Color(0xFFFF9800)
        ReorderPriority.MEDIUM -> Color(0xFFFFC107)
        ReorderPriority.LOW -> Blue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(priorityColor.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = priorityColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = alert.itemName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Black
                        )
                        Text(
                            text = formatRelativeTime(alert.createdAt),
                            fontSize = 12.sp,
                            color = Black.copy(alpha = 0.5f)
                        )
                    }
                }
                Surface(
                    color = priorityColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = alert.priority.name,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = priorityColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Alert Details
            Surface(
                color = Gray,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DetailItem("Current Stock", alert.currentStock.toString())
                        DetailItem("Min Stock", alert.minStock.toString())
                        DetailItem("Suggested", "+${alert.suggestedReorder}")
                    }
                }
            }

            if (alert.reorderReason.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = alert.reorderReason,
                    fontSize = 12.sp,
                    color = Black.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAcknowledge,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Acknowledge", fontSize = 12.sp)
                }
                Button(
                    onClick = onReorder,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = priorityColor)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Request Reorder", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun DetailItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = Black.copy(alpha = 0.5f))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Black)
    }
}

// ==================== DIALOGS ====================

@Composable
fun InventoryItemDetailDialog(
    item: InventoryModel,
    onDismiss: () -> Unit,
    onAdjustStock: () -> Unit,
    onRequestReorder: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Whitee,
        title = {
            Column {
                Text(text = item.itemName, fontWeight = FontWeight.Bold)
                Text(text = item.category, fontSize = 14.sp, color = Black.copy(alpha = 0.6f))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Stock Progress
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Stock Level", fontSize = 12.sp, color = Black.copy(alpha = 0.6f))
                        Text("${item.stockOnHand} / ${item.maxStock}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { item.stockPercentage },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = when {
                            item.stockOnHand == 0 -> Color.Red
                            item.isLowStock -> Color(0xFFFF9800)
                            else -> Color(0xFF4CAF50)
                        }
                    )
                }

                Divider()

                DetailRow("Location", item.location)
                DetailRow("Unit Price", formatCurrency(item.unitPrice))
                DetailRow("Stock Value", formatCurrency(item.stockValue))
                DetailRow("Min Stock", item.minStock.toString())
                DetailRow("Max Stock", item.maxStock.toString())
                DetailRow("Barcode", item.barcode.ifEmpty { "N/A" })
                DetailRow("Supplier", item.supplier.ifEmpty { "N/A" })
                DetailRow("Last Updated", formatDateTime(item.lastUpdated))
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.isLowStock || item.stockOnHand == 0) {
                    Button(
                        onClick = onRequestReorder,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                    ) {
                        Text("Reorder")
                    }
                }
                Button(
                    onClick = onAdjustStock,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Adjust Stock")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Black.copy(alpha = 0.6f))
            }
        }
    )
}

@Composable
fun AdjustStockDialog(
    item: InventoryModel,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var quantity by remember { mutableStateOf("") }
    var isAdding by remember { mutableStateOf(true) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Whitee,
        title = { Text("Adjust Stock - ${item.itemName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Current Stock: ${item.stockOnHand}", color = Black.copy(alpha = 0.7f))

                // Add/Remove Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isAdding,
                        onClick = { isAdding = true },
                        label = { Text("Add Stock") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4CAF50),
                            selectedLabelColor = Whitee
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isAdding,
                        onClick = { isAdding = false },
                        label = { Text("Remove Stock") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.Red,
                            selectedLabelColor = Whitee
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter { c -> c.isDigit() } },
                    label = { Text("Quantity") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    minLines = 2
                )

                val qty = quantity.toIntOrNull() ?: 0
                val newStock = if (isAdding) item.stockOnHand + qty else (item.stockOnHand - qty).coerceAtLeast(0)
                Text(
                    text = "New Stock: $newStock",
                    fontWeight = FontWeight.Medium,
                    color = if (newStock <= item.minStock) Color(0xFFFF9800) else Color(0xFF4CAF50)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantity.toIntOrNull() ?: 0
                    val finalQty = if (isAdding) qty else -qty
                    onConfirm(finalQty, reason.ifEmpty { if (isAdding) "Stock added" else "Stock removed" })
                },
                enabled = quantity.isNotEmpty() && (quantity.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Black.copy(alpha = 0.6f))
            }
        }
    )
}

@Composable
fun RequestReorderDialog(
    item: InventoryModel,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var quantity by remember { mutableStateOf(item.reorderQuantity.toString()) }
    var reason by remember { mutableStateOf("Stock below minimum level") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Whitee,
        title = { Text("Request Reorder - ${item.itemName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    color = Color(0xFFFF9800).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Current: ${item.stockOnHand}", fontSize = 12.sp)
                            Text("Minimum: ${item.minStock}", fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter { c -> c.isDigit() } },
                    label = { Text("Reorder Quantity") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    minLines = 2
                )

                val qty = quantity.toIntOrNull() ?: 0
                Text(
                    text = "After reorder: ${item.stockOnHand + qty} units",
                    fontWeight = FontWeight.Medium,
                    color = Blue
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantity.toIntOrNull() ?: 0
                    onConfirm(qty, reason)
                },
                enabled = quantity.isNotEmpty() && (quantity.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Submit Reorder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Black.copy(alpha = 0.6f))
            }
        }
    )
}

// ==================== HELPER COMPONENTS ====================

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Black
        )
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText, color = Blue, fontSize = 14.sp)
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = Black.copy(alpha = 0.6f))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Black)
    }
}

// ==================== UTILITY FUNCTIONS ====================

private fun formatCurrency(amount: Double): String {
    return "NPR ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
}

private fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60000 -> "Just now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        diff < 604800000 -> "${diff / 86400000}d ago"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(timestamp))
    }
}

@Preview(showBackground = true)
@Composable
fun InventoryPreview() {
    InventoryBody()
}
