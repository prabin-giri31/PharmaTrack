package com.example.pharmatrack.screens.superadmin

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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.ActivityViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityLogScreen(
    viewModel: ActivityViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.selectedActivity) {
        if (uiState.selectedActivity != null) {
            showDetailSheet = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Activity Logs")
                        Text(
                            "${uiState.activities.totalCount} total activities",
                            fontSize = 12.sp,
                            color = Whitee.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A237E),
                    titleContentColor = Whitee
                ),
                actions = {
                    Box {
                        IconButton(onClick = { showExportMenu = true }) {
                            Icon(Icons.Default.FileDownload, "Export", tint = Whitee)
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export as CSV") },
                                leadingIcon = { Icon(Icons.Default.Description, null) },
                                onClick = {
                                    showExportMenu = false
                                    viewModel.exportActivities("csv") { path, error ->
                                        // Handle export result
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                                onClick = {
                                    showExportMenu = false
                                    viewModel.exportActivities("pdf") { _, _ -> }
                                }
                            )
                        }
                    }
                    IconButton(onClick = { showFilterSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (hasActiveFilters(uiState.filter)) {
                                    Badge { Text("!") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.FilterList, "Filter", tint = Whitee)
                        }
                    }
                    IconButton(onClick = { viewModel.loadActivities() }) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = Whitee)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF5F5F5))
        ) {
            // Search Bar
            OutlinedTextField(
                value = uiState.filter.searchQuery,
                onValueChange = { viewModel.searchActivities(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search activities...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (uiState.filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchActivities("") }) {
                            Icon(Icons.Default.Clear, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Whitee,
                    focusedContainerColor = Whitee
                )
            )

            // Summary Cards
            ActivitySummaryRow(summary = uiState.summary)

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Filters
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.filter.module == null,
                        onClick = { viewModel.filterByModule(null) },
                        label = { Text("All Modules") }
                    )
                }
                items(SystemModule.values().toList()) { module ->
                    FilterChip(
                        selected = uiState.filter.module == module,
                        onClick = {
                            viewModel.filterByModule(
                                if (uiState.filter.module == module) null else module
                            )
                        },
                        label = { Text(module.displayName()) },
                        leadingIcon = {
                            Icon(
                                getModuleIcon(module),
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Activity List
            if (uiState.isLoading && uiState.activities.activities.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Blue)
                }
            } else if (uiState.activities.activities.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.History,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No activities found", color = Color.Gray)
                        if (hasActiveFilters(uiState.filter)) {
                            TextButton(onClick = { viewModel.clearFilters() }) {
                                Text("Clear Filters")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        uiState.activities.activities,
                        key = { it.activityId }
                    ) { activity ->
                        ActivityLogCard(
                            activity = activity,
                            dateFormat = shortDateFormat,
                            onClick = { viewModel.selectActivity(activity.activityId) }
                        )
                    }

                    // Load More
                    if (uiState.activities.hasMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(32.dp),
                                        color = Blue
                                    )
                                } else {
                                    TextButton(onClick = { viewModel.loadMoreActivities() }) {
                                        Text("Load More")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.ExpandMore, null)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Showing ${uiState.activities.activities.size} of ${uiState.activities.totalCount}",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // Filter Sheet
    if (showFilterSheet) {
        ActivityFilterSheet(
            currentFilter = uiState.filter,
            onDismiss = { showFilterSheet = false },
            onApply = { filter ->
                viewModel.updateFilter(filter)
                showFilterSheet = false
            },
            onClear = {
                viewModel.clearFilters()
                showFilterSheet = false
            }
        )
    }

    // Detail Sheet
    if (showDetailSheet && uiState.selectedActivity != null) {
        ActivityDetailSheet(
            activity = uiState.selectedActivity!!,
            dateFormat = dateFormat,
            onDismiss = {
                showDetailSheet = false
                viewModel.clearSelection()
            }
        )
    }
}

@Composable
private fun ActivitySummaryRow(summary: ActivitySummary) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Whitee)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryChip(
                label = "Today",
                value = summary.todayActivities,
                color = Blue
            )
            SummaryChip(
                label = "Logins",
                value = summary.loginCount,
                color = Color(0xFF9C27B0)
            )
            SummaryChip(
                label = "Creates",
                value = summary.createCount,
                color = Color(0xFF4CAF50)
            )
            SummaryChip(
                label = "Updates",
                value = summary.updateCount,
                color = Color(0xFFFF9800)
            )
            SummaryChip(
                label = "Deletes",
                value = summary.deleteCount,
                color = Color(0xFFF44336)
            )
        }
    }
}

@Composable
private fun SummaryChip(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$value",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(label, fontSize = 10.sp, color = Color.Gray)
    }
}

@Composable
private fun ActivityLogCard(
    activity: ActivityModel,
    dateFormat: SimpleDateFormat,
    onClick: () -> Unit
) {
    val (icon, iconColor) = getActionIconAndColor(activity.action)
    val moduleColor = getModuleColor(activity.module)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Action Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activity.description,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Person,
                                null,
                                modifier = Modifier.size(14.dp),
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                activity.userName,
                                fontSize = 12.sp,
                                color = Blue,
                                fontWeight = FontWeight.Medium
                            )
                            Text(" • ", fontSize = 12.sp, color = Color.Gray)
                            Text(
                                activity.userRole.displayName(),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Surface(
                        color = moduleColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            activity.module.displayName(),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            color = moduleColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            null,
                            modifier = Modifier.size(14.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            dateFormat.format(Date(activity.timestamp)),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Language,
                            null,
                            modifier = Modifier.size(14.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            activity.ipAddress,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityFilterSheet(
    currentFilter: ActivityFilter,
    onDismiss: () -> Unit,
    onApply: (ActivityFilter) -> Unit,
    onClear: () -> Unit
) {
    var selectedModule by remember { mutableStateOf(currentFilter.module) }
    var selectedAction by remember { mutableStateOf(currentFilter.action) }
    var startDate by remember { mutableStateOf(currentFilter.startDate) }
    var endDate by remember { mutableStateOf(currentFilter.endDate) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Whitee
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Filter Activities",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClear) {
                    Text("Clear All")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Module Filter
            Text("By Module", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedModule == null,
                        onClick = { selectedModule = null },
                        label = { Text("All") }
                    )
                }
                items(SystemModule.values().toList()) { module ->
                    FilterChip(
                        selected = selectedModule == module,
                        onClick = { selectedModule = module },
                        label = { Text(module.displayName()) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Filter
            Text("By Action", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedAction == null,
                        onClick = { selectedAction = null },
                        label = { Text("All") }
                    )
                }
                items(ActivityAction.values().toList()) { action ->
                    FilterChip(
                        selected = selectedAction == action,
                        onClick = { selectedAction = action },
                        label = { Text(action.displayName()) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date Range
            Text("Date Range", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showStartDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        startDate?.let { dateFormat.format(Date(it)) } ?: "Start Date",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showEndDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        endDate?.let { dateFormat.format(Date(it)) } ?: "End Date",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (startDate != null || endDate != null) {
                TextButton(
                    onClick = {
                        startDate = null
                        endDate = null
                    }
                ) {
                    Text("Clear Dates")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onApply(
                        currentFilter.copy(
                            module = selectedModule,
                            action = selectedAction,
                            startDate = startDate,
                            endDate = endDate
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Apply Filters")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Date Pickers
    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDate = datePickerState.selectedDateMillis
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endDate = datePickerState.selectedDateMillis
                    showEndDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityDetailSheet(
    activity: ActivityModel,
    dateFormat: SimpleDateFormat,
    onDismiss: () -> Unit
) {
    val (icon, iconColor) = getActionIconAndColor(activity.action)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Whitee
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = iconColor)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        activity.action.displayName(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        activity.module.displayName(),
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Description
            Text("Description", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(activity.description, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Details Grid
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(
                        icon = Icons.Default.Person,
                        label = "User",
                        value = activity.userName
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailItem(
                        icon = Icons.Default.Badge,
                        label = "Role",
                        value = activity.userRole.displayName()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(
                        icon = Icons.Default.Schedule,
                        label = "Timestamp",
                        value = dateFormat.format(Date(activity.timestamp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailItem(
                        icon = Icons.Default.Fingerprint,
                        label = "Activity ID",
                        value = activity.activityId
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Technical Details
            Text("Technical Details", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("IP Address", fontSize = 12.sp, color = Color.Gray)
                        Text(activity.ipAddress, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("User Agent", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            activity.userAgent.take(30) + "...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    if (activity.details.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        activity.details.forEach { (key, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    key.replaceFirstChar { it.uppercase() },
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Close")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun DetailItem(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, modifier = Modifier.size(16.dp), tint = Color.Gray)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 11.sp, color = Color.Gray)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// Helper functions
private fun hasActiveFilters(filter: ActivityFilter): Boolean {
    return filter.module != null ||
           filter.action != null ||
           filter.userId != null ||
           filter.startDate != null ||
           filter.endDate != null ||
           filter.searchQuery.isNotBlank()
}

private fun getActionIconAndColor(action: ActivityAction): Pair<ImageVector, Color> {
    return when (action) {
        ActivityAction.CREATE -> Icons.Default.Add to Color(0xFF4CAF50)
        ActivityAction.UPDATE -> Icons.Default.Edit to Blue
        ActivityAction.DELETE -> Icons.Default.Delete to Color(0xFFF44336)
        ActivityAction.LOGIN -> Icons.Default.Login to Color(0xFF9C27B0)
        ActivityAction.LOGOUT -> Icons.Default.Logout to Color.Gray
        ActivityAction.VIEW -> Icons.Default.Visibility to Color(0xFF607D8B)
        ActivityAction.EXPORT -> Icons.Default.FileDownload to Color(0xFF00BCD4)
        ActivityAction.IMPORT -> Icons.Default.FileUpload to Color(0xFF009688)
        ActivityAction.APPROVE -> Icons.Default.CheckCircle to Color(0xFF4CAF50)
        ActivityAction.REJECT -> Icons.Default.Cancel to Color(0xFFF44336)
        ActivityAction.SUSPEND -> Icons.Default.Block to Color(0xFFFF9800)
        ActivityAction.ACTIVATE -> Icons.Default.PlayArrow to Color(0xFF4CAF50)
    }
}

private fun getModuleIcon(module: SystemModule): ImageVector {
    return when (module) {
        SystemModule.DASHBOARD -> Icons.Default.Dashboard
        SystemModule.INVENTORY -> Icons.Default.Inventory
        SystemModule.SALES -> Icons.Default.ShoppingCart
        SystemModule.PURCHASE -> Icons.Default.ShoppingBasket
        SystemModule.PAYABLES -> Icons.Default.Receipt
        SystemModule.USERS -> Icons.Default.People
        SystemModule.SETTINGS -> Icons.Default.Settings
        SystemModule.REPORTS -> Icons.Default.Assessment
        SystemModule.AUTHENTICATION -> Icons.Default.Security
    }
}

private fun getModuleColor(module: SystemModule): Color {
    return when (module) {
        SystemModule.DASHBOARD -> Blue
        SystemModule.INVENTORY -> Color(0xFF4CAF50)
        SystemModule.SALES -> Color(0xFFFF9800)
        SystemModule.PURCHASE -> Color(0xFF9C27B0)
        SystemModule.PAYABLES -> Color(0xFFE65100)
        SystemModule.USERS -> Color(0xFF00BCD4)
        SystemModule.SETTINGS -> Color.Gray
        SystemModule.REPORTS -> Color(0xFF3F51B5)
        SystemModule.AUTHENTICATION -> Color(0xFFF44336)
    }
}
