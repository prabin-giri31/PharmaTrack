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
import com.example.pharmatrack.viewModel.SuperAdminDashboardViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOverviewScreen(
    viewModel: SuperAdminDashboardViewModel,
    onNavigateToUsers: () -> Unit,
    onNavigateToActivityLogs: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val alerts by viewModel.alerts.collectAsState()

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "NP")) }
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Dashboard", fontWeight = FontWeight.Bold)
                        Text(
                            "System Overview",
                            fontSize = 12.sp,
                            color = Whitee.copy(alpha = 0.7f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A237E),
                    titleContentColor = Whitee
                ),
                actions = {
                    // Alerts badge
                    BadgedBox(
                        badge = {
                            if (alerts.count { !it.isRead } > 0) {
                                Badge { Text("${alerts.count { !it.isRead }}") }
                            }
                        }
                    ) {
                        IconButton(onClick = { /* Show alerts */ }) {
                            Icon(Icons.Default.Notifications, "Alerts", tint = Whitee)
                        }
                    }
                    IconButton(onClick = { viewModel.refreshDashboard() }) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = Whitee)
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Blue)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Color(0xFFF5F5F5)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Actions
                item {
                    Text(
                        "Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            QuickActionButton(
                                icon = Icons.Default.PersonAdd,
                                label = "Add User",
                                color = Blue,
                                onClick = onNavigateToUsers
                            )
                        }
                        item {
                            QuickActionButton(
                                icon = Icons.Default.History,
                                label = "View Logs",
                                color = Color(0xFF4CAF50),
                                onClick = onNavigateToActivityLogs
                            )
                        }
                        item {
                            QuickActionButton(
                                icon = Icons.Default.Settings,
                                label = "Settings",
                                color = Color(0xFF9C27B0),
                                onClick = onNavigateToSettings
                            )
                        }
                        item {
                            QuickActionButton(
                                icon = Icons.Default.Backup,
                                label = "Backup",
                                color = Color(0xFFFF9800),
                                onClick = { /* Trigger backup */ }
                            )
                        }
                    }
                }

                // Summary Stats Cards
                item {
                    Text(
                        "Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            title = "Total Users",
                            value = "${uiState.stats?.totalUsers ?: 0}",
                            subtitle = "${uiState.stats?.activeUsers ?: 0} active",
                            icon = Icons.Default.People,
                            color = Blue,
                            onClick = onNavigateToUsers
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            title = "Pharmacies",
                            value = "${uiState.stats?.totalPharmacies ?: 0}",
                            subtitle = "Connected",
                            icon = Icons.Default.Store,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            title = "Total Revenue",
                            value = currencyFormat.format(uiState.stats?.totalRevenue ?: 0),
                            subtitle = "This month",
                            icon = Icons.Default.TrendingUp,
                            color = Color(0xFFFF9800)
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            title = "Alerts",
                            value = "${uiState.stats?.alertsCount ?: 0}",
                            subtitle = "Pending",
                            icon = Icons.Default.Warning,
                            color = if ((uiState.stats?.alertsCount ?: 0) > 0) Color(0xFFF44336) else Color.Gray
                        )
                    }
                }

                // System Health
                item {
                    SystemHealthCard(health = uiState.stats?.systemHealth)
                }

                // Charts Section (Placeholder)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Sales Trend",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { /* View full chart */ }) {
                                    Text("View Details")
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            // Chart placeholder
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .background(
                                        Color(0xFFF5F5F5),
                                        RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.ShowChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Sales trend chart",
                                        color = Color.Gray,
                                        fontSize = 14.sp
                                    )
                                    uiState.chartData?.salesTrend?.let { data ->
                                        if (data.isNotEmpty()) {
                                            val total = data.sumOf { it.amount }
                                            Text(
                                                "Total: ${currencyFormat.format(total)}",
                                                color = Blue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Activity Feed
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Whitee)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Recent Activity",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onNavigateToActivityLogs) {
                                    Text("View All")
                                    Icon(
                                        Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            uiState.stats?.recentActivities?.take(5)?.forEach { activity ->
                                ActivityFeedItem(
                                    activity = activity,
                                    dateFormat = dateFormat
                                )
                                if (activity != uiState.stats?.recentActivities?.last()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                }
                            } ?: Text(
                                "No recent activity",
                                color = Color.Gray,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }
                }

                // System Alerts
                if (alerts.isNotEmpty()) {
                    item {
                        Text(
                            "System Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(alerts.filter { !it.isRead }.take(3)) { alert ->
                        AlertCard(
                            alert = alert,
                            onDismiss = { viewModel.markAlertRead(alert.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(100.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        colors = CardDefaults.cardColors(containerColor = Whitee),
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
                        title,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        value,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitle,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemHealthCard(health: SystemHealth?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "System Health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                health?.status?.let { status ->
                    val (color, icon) = when (status) {
                        SystemHealthStatus.HEALTHY -> Color(0xFF4CAF50) to Icons.Default.CheckCircle
                        SystemHealthStatus.WARNING -> Color(0xFFFF9800) to Icons.Default.Warning
                        SystemHealthStatus.CRITICAL -> Color(0xFFF44336) to Icons.Default.Error
                    }
                    Surface(
                        color = color.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(status.displayName(), color = color, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HealthMetric(
                    label = "CPU",
                    value = health?.cpuUsage ?: 0f,
                    modifier = Modifier.weight(1f)
                )
                HealthMetric(
                    label = "Memory",
                    value = health?.memoryUsage ?: 0f,
                    modifier = Modifier.weight(1f)
                )
                HealthMetric(
                    label = "Disk",
                    value = health?.diskUsage ?: 0f,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Storage,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Database: ${health?.databaseStatus ?: "Unknown"}",
                        fontSize = 12.sp,
                        color = if (health?.databaseStatus == "Connected") Color(0xFF4CAF50) else Color.Gray
                    )
                }
                Text(
                    "Uptime: ${formatUptime(health?.uptime ?: 0)}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun HealthMetric(
    label: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    val color = when {
        value > 80 -> Color(0xFFF44336)
        value > 60 -> Color(0xFFFF9800)
        else -> Color(0xFF4CAF50)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { value / 100f },
                modifier = Modifier.size(50.dp),
                color = color,
                trackColor = Color(0xFFE0E0E0),
                strokeWidth = 4.dp
            )
            Text(
                "${value.toInt()}%",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
private fun ActivityFeedItem(
    activity: ActivityModel,
    dateFormat: SimpleDateFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        val (icon, color) = when (activity.action) {
            ActivityAction.CREATE -> Icons.Default.Add to Color(0xFF4CAF50)
            ActivityAction.UPDATE -> Icons.Default.Edit to Blue
            ActivityAction.DELETE -> Icons.Default.Delete to Color(0xFFF44336)
            ActivityAction.LOGIN -> Icons.Default.Login to Color(0xFF9C27B0)
            ActivityAction.LOGOUT -> Icons.Default.Logout to Color.Gray
            ActivityAction.APPROVE -> Icons.Default.CheckCircle to Color(0xFF4CAF50)
            ActivityAction.REJECT -> Icons.Default.Cancel to Color(0xFFF44336)
            else -> Icons.Default.Info to Color.Gray
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                activity.description,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    activity.userName,
                    fontSize = 12.sp,
                    color = Blue,
                    fontWeight = FontWeight.Medium
                )
                Text(" • ", fontSize = 12.sp, color = Color.Gray)
                Text(
                    dateFormat.format(Date(activity.timestamp)),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun AlertCard(
    alert: SystemAlert,
    onDismiss: () -> Unit
) {
    val (bgColor, iconColor, icon) = when (alert.severity) {
        AlertSeverity.INFO -> Triple(Color(0xFFE3F2FD), Blue, Icons.Default.Info)
        AlertSeverity.WARNING -> Triple(Color(0xFFFFF8E1), Color(0xFFFF9800), Icons.Default.Warning)
        AlertSeverity.ERROR -> Triple(Color(0xFFFFEBEE), Color(0xFFF44336), Icons.Default.Error)
        AlertSeverity.CRITICAL -> Triple(Color(0xFFFFCDD2), Color(0xFFD32F2F), Icons.Default.Error)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, null, tint = iconColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    alert.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    alert.message,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    "Dismiss",
                    modifier = Modifier.size(16.dp),
                    tint = Color.Gray
                )
            }
        }
    }
}

private fun formatUptime(millis: Long): String {
    val days = millis / (24 * 60 * 60 * 1000)
    val hours = (millis % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000)
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h"
        else -> "<1h"
    }
}
