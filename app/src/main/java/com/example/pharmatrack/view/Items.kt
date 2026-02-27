package com.example.pharmatrack.view

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.R
import com.example.pharmatrack.model.ItemGroupModel
import com.example.pharmatrack.model.ItemModel
import com.example.pharmatrack.repository.ItemGroupRepoImpl
import com.example.pharmatrack.repository.ItemRepoImpl
import com.example.pharmatrack.ui.theme.Black
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Gray
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.ItemViewModel
import com.example.pharmatrack.viewModel.ItemsTab

class Items : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItemsBody()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsBody() {
    val context = LocalContext.current
    val viewModel = remember { ItemViewModel(ItemRepoImpl(), ItemGroupRepoImpl()) }
    
    val items by viewModel.items.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val selectedGroup by viewModel.selectedGroup.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val error by viewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showItemDetail by remember { mutableStateOf<ItemModel?>(null) }
    var showGroupDetail by remember { mutableStateOf<ItemGroupModel?>(null) }

    // Filter items based on search and selected group
    val filteredItems = remember(items, searchQuery, selectedGroup) {
        items.filter { item ->
            val matchesSearch = searchQuery.isEmpty() ||
                    item.name.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true)
            val matchesGroup = selectedGroup == null || item.groupId == selectedGroup?.id
            matchesSearch && matchesGroup
        }
    }

    PharmaTrackShell(
        title = "Items",
        currentModule = "Items Catalog"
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
                    selectedTabIndex = if (currentTab == ItemsTab.ALL_ITEMS) 0 else 1,
                    containerColor = Whitee,
                    contentColor = Blue,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[if (currentTab == ItemsTab.ALL_ITEMS) 0 else 1]),
                            color = Blue
                        )
                    }
                ) {
                    Tab(
                        selected = currentTab == ItemsTab.ALL_ITEMS,
                        onClick = { viewModel.setCurrentTab(ItemsTab.ALL_ITEMS) },
                        text = { Text("All Items", fontWeight = FontWeight.Medium) },
                        icon = { Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    )
                    Tab(
                        selected = currentTab == ItemsTab.ITEM_GROUPS,
                        onClick = { viewModel.setCurrentTab(ItemsTab.ITEM_GROUPS) },
                        text = { Text("Item Groups", fontWeight = FontWeight.Medium) },
                        icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    )
                }

                // Content based on selected tab
                when (currentTab) {
                    ItemsTab.ALL_ITEMS -> {
                        AllItemsContent(
                            items = filteredItems,
                            groups = groups,
                            isLoading = isLoading,
                            searchQuery = searchQuery,
                            selectedGroup = selectedGroup,
                            onSearchQueryChange = { searchQuery = it },
                            onGroupSelect = { viewModel.selectGroup(it) },
                            onItemClick = { showItemDetail = it },
                            onAddClick = { context.startActivity(Intent(context, AddItem::class.java)) },
                            viewModel = viewModel
                        )
                    }
                    ItemsTab.ITEM_GROUPS -> {
                        ItemGroupsContent(
                            groups = groups,
                            isLoading = isLoading,
                            onGroupClick = { showGroupDetail = it },
                            viewModel = viewModel
                        )
                    }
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
                    }
                ) {
                    Text(errorMsg)
                }
            }
        }
    }

    // Item Detail Dialog
    showItemDetail?.let { item ->
        ItemDetailDialog(
            item = item,
            groups = groups,
            onDismiss = { showItemDetail = null },
            onEdit = { 
                // Navigate to edit screen (can be implemented)
                showItemDetail = null
            },
            onDelete = {
                viewModel.deleteItem(item.id) { success, _ ->
                    if (success) showItemDetail = null
                }
            }
        )
    }

    // Group Detail Dialog
    showGroupDetail?.let { group ->
        GroupDetailDialog(
            group = group,
            itemCount = viewModel.getItemCountForGroup(group.id),
            onDismiss = { showGroupDetail = null },
            onViewItems = {
                viewModel.selectGroup(group)
                viewModel.setCurrentTab(ItemsTab.ALL_ITEMS)
                showGroupDetail = null
            }
        )
    }
}

@Composable
fun AllItemsContent(
    items: List<ItemModel>,
    groups: List<ItemGroupModel>,
    isLoading: Boolean,
    searchQuery: String,
    selectedGroup: ItemGroupModel?,
    onSearchQueryChange: (String) -> Unit,
    onGroupSelect: (ItemGroupModel?) -> Unit,
    onItemClick: (ItemModel) -> Unit,
    onAddClick: () -> Unit,
    viewModel: ItemViewModel
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search Section
            Column(
                modifier = Modifier
                    .background(Whitee)
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search medicines...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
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

                // Group Filter Chips
                if (groups.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedGroup == null,
                                onClick = { onGroupSelect(null) },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Blue,
                                    selectedLabelColor = Whitee
                                )
                            )
                        }
                        items(groups) { group ->
                            FilterChip(
                                selected = selectedGroup?.id == group.id,
                                onClick = { onGroupSelect(group) },
                                label = { Text(group.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Blue,
                                    selectedLabelColor = Whitee
                                )
                            )
                        }
                    }
                }
            }

            // Items List
            when {
                isLoading && items.isEmpty() -> {
                    LoadingState()
                }
                items.isEmpty() -> {
                    EmptyState(
                        title = if (searchQuery.isNotEmpty() || selectedGroup != null) 
                            "No items found" else "No items yet",
                        subtitle = if (searchQuery.isNotEmpty()) 
                            "Try a different search term" 
                        else if (selectedGroup != null) 
                            "No items in ${selectedGroup.name}"
                        else 
                            "Add your first item to get started",
                        icon = Icons.Default.Search
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Results count
                        item {
                            Text(
                                text = "${items.size} item${if (items.size != 1) "s" else ""} found",
                                fontSize = 14.sp,
                                color = Black.copy(alpha = 0.6f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        items(items) { item ->
                            ItemCard(
                                item = item,
                                groupName = groups.find { it.id == item.groupId }?.name,
                                onClick = { onItemClick(item) }
                            )
                        }
                        // Bottom spacer for FAB
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = onAddClick,
            containerColor = Blue,
            contentColor = Whitee,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Item")
        }
    }
}

@Composable
fun ItemGroupsContent(
    groups: List<ItemGroupModel>,
    isLoading: Boolean,
    onGroupClick: (ItemGroupModel) -> Unit,
    viewModel: ItemViewModel
) {
    when {
        isLoading && groups.isEmpty() -> {
            LoadingState()
        }
        groups.isEmpty() -> {
            EmptyState(
                title = "No item groups",
                subtitle = "Create groups to organize your inventory",
                icon = Icons.Default.Build
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "${groups.size} group${if (groups.size != 1) "s" else ""}",
                        fontSize = 14.sp,
                        color = Black.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(groups) { group ->
                    GroupCard(
                        group = group,
                        itemCount = viewModel.getItemCountForGroup(group.id),
                        onClick = { onGroupClick(group) }
                    )
                }
            }
        }
    }
}

@Composable
fun ItemCard(
    item: ItemModel,
    groupName: String? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Blue.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_shopping_basket_24),
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.category,
                        fontSize = 14.sp,
                        color = Black.copy(alpha = 0.6f)
                    )
                    if (groupName != null) {
                        Surface(
                            color = Blue.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = groupName,
                                fontSize = 10.sp,
                                color = Blue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Stock: ${item.stockQuantity} ${item.unitOfMeasure}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (item.stockQuantity < item.reorderLevel) Color.Red else Color.DarkGray
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "NPR ${item.price}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Blue
                )
                if (item.stockQuantity < item.reorderLevel) {
                    Surface(
                        color = Color.Red.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "Low Stock",
                            color = Color.Red,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupCard(
    group: ItemGroupModel,
    itemCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Black
                )
                Text(
                    text = group.description,
                    fontSize = 14.sp,
                    color = Black.copy(alpha = 0.6f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = Blue.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "$itemCount items",
                        color = Blue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Black.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Blue)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading...",
                color = Black.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Blue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Black
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = Black.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ItemDetailDialog(
    item: ItemModel,
    groups: List<ItemGroupModel>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val groupName = groups.find { it.id == item.groupId }?.name ?: "Uncategorized"
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Whitee,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Blue.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_shopping_basket_24),
                        contentDescription = null,
                        tint = Blue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = item.name, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Category", item.category)
                DetailRow("Group", groupName)
                DetailRow("Price", "NPR ${item.price}")
                DetailRow("Stock", "${item.stockQuantity} ${item.unitOfMeasure}")
                DetailRow("Manufacturer", item.manufacturer.ifEmpty { "N/A" })
                DetailRow("Barcode", item.barcode.ifEmpty { "N/A" })
                if (item.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Description",
                        fontSize = 12.sp,
                        color = Black.copy(alpha = 0.6f)
                    )
                    Text(
                        text = item.description,
                        fontSize = 14.sp,
                        color = Black
                    )
                }

                // Stock warning
                if (item.stockQuantity < item.reorderLevel) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color.Red.copy(alpha = 0.1f),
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
                                tint = Color.Red,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stock below reorder level (${item.reorderLevel})",
                                color = Color.Red,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { showDeleteConfirm = true }) {
                    Text("Delete", color = Color.Red)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Edit")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Black.copy(alpha = 0.6f))
            }
        }
    )

    // Delete confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Whitee,
            title = { Text("Delete Item?") },
            text = { Text("Are you sure you want to delete \"${item.name}\"? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = Black.copy(alpha = 0.6f))
                }
            }
        )
    }
}

@Composable
fun GroupDetailDialog(
    group: ItemGroupModel,
    itemCount: Int,
    onDismiss: () -> Unit,
    onViewItems: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Whitee,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Blue.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = Blue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = group.name, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = group.description,
                    fontSize = 14.sp,
                    color = Black.copy(alpha = 0.8f)
                )
                
                Surface(
                    color = Blue.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$itemCount item${if (itemCount != 1) "s" else ""} in this group",
                            color = Blue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewItems,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("View Items")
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
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Black.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Black
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ItemsPreview() {
    ItemsBody()
}
