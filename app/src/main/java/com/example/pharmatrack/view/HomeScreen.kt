package com.example.pharmatrack.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.R
import com.example.pharmatrack.model.DashboardTimeRange
import com.example.pharmatrack.repository.DashboardRepoImpl
import com.example.pharmatrack.ui.theme.Black
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Gray
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.DashboardViewModel
import com.example.pharmatrack.viewModel.DashboardUiState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class HomeScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeScreenBody()
        }
    }
}

class DashboardViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DashboardViewModel(DashboardRepoImpl()) as T
    }
}

@Composable
fun HomeScreenBody() {
    val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModelFactory())
    val uiState by viewModel.uiState.collectAsState()
    
    PharmaTrackShell(
        title = "Dashboard",
        currentModule = "Overview"
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(color = Gray)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Welcome to PharmaTrack",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Black
                )
            }

            // Summary Card
            item {
                Column(modifier = Modifier.fillMaxWidth()
                    .background(Blue, shape = RoundedCornerShape(15.dp))
                ) {
                    var expanded by remember { mutableStateOf(false) }
                    val timeRanges = listOf(
                        DashboardTimeRange.TODAY to "Today",
                        DashboardTimeRange.YESTERDAY to "Yesterday",
                        DashboardTimeRange.LAST_WEEK to "Last Week",
                        DashboardTimeRange.LAST_MONTH to "Last 1 Month"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Inventory Summary",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Whitee
                        )

                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { expanded = true }
                            ) {
                                Icon(painterResource(R.drawable.baseline_filter_alt_24), null, tint = Whitee)
                                Text(
                                    uiState.timeRange.displayName, 
                                    color = Whitee, 
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Icon(painterResource(R.drawable.baseline_arrow_drop_down_24), null, tint = Whitee)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                timeRanges.forEach { (range, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        viewModel.setTimeRange(range)
                                        expanded = false
                                    })
                                }
                            }
                        }
                    }
                    
                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Whitee)
                        }
                    } else {
                        // Get metrics from Firebase data
                        val metrics = uiState.snapshot.metrics
                        val revenue = metrics.find { it.label == "Revenue" }?.value ?: "NPR 0"
                        val outstanding = metrics.find { it.label == "Outstanding" }?.value ?: "NPR 0"
                        
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                            StatItem(label = "Revenue", value = revenue, modifier = Modifier.weight(1f))
                            StatItem(label = "Outstanding", value = outstanding, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                            val lowStock = metrics.find { it.label == "Low Stock" }?.value ?: "0 items"
                            val expiring = metrics.find { it.label == "Expiring" }?.value ?: "0 items"
                            StatItem(label = "Low Stock", value = lowStock, modifier = Modifier.weight(1f))
                            StatItem(label = "Expiring", value = expiring, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Sales Graph Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Whitee),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sales Trend",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Black
                            )
                            if (!uiState.isLoading && uiState.snapshot.trend.isNotEmpty()) {
                                val trend = uiState.snapshot.trend
                                val firstVal = trend.firstOrNull()?.value ?: 0f
                                val lastVal = trend.lastOrNull()?.value ?: 0f
                                val percentChange = if (firstVal > 0) ((lastVal - firstVal) / firstVal * 100) else 0f
                                val isPositive = percentChange >= 0
                                
                                Surface(
                                    color = if (isPositive) Color.Green.copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${if (isPositive) "+" else ""}${"%.1f".format(percentChange)}%",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = if (isPositive) Color.Green else Color.Red,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Blue)
                            }
                        } else {
                            // Sales Graph from Firebase
                            val trendData = uiState.snapshot.trend.map { it.value }
                            if (trendData.isEmpty() || trendData.all { it == 0f }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No sales data available",
                                        color = Color.Gray
                                    )
                                }
                            } else {
                                SalesLineGraph(
                                    salesData = trendData,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // X-axis labels from Firebase
                        if (!uiState.isLoading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                uiState.snapshot.trend.forEach { point ->
                                    Text(
                                        text = point.label,
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Stats Row - from Firebase metrics
            item {
                val lowStockCount = uiState.snapshot.metrics
                    .find { it.label == "Low Stock" }?.value
                    ?.replace(" items", "")?.replace(" alerts", "") ?: "0"
                val expiringCount = uiState.snapshot.metrics
                    .find { it.label == "Expiring" }?.value
                    ?.replace(" items", "") ?: "0"
                val pendingAlerts = uiState.snapshot.alerts.count { it.id.contains("pending") }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickStatCard(
                        title = "Low Stock",
                        value = lowStockCount,
                        color = Color(0xFFFF9800),
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatCard(
                        title = "Expiring Soon",
                        value = expiringCount,
                        color = Color.Red,
                        modifier = Modifier.weight(1f)
                    )
                    QuickStatCard(
                        title = "Alerts",
                        value = uiState.snapshot.alerts.size.toString(),
                        color = Blue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            
            // Error message
            if (uiState.error != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f))
                    ) {
                        Text(
                            text = uiState.error ?: "",
                            modifier = Modifier.padding(16.dp),
                            color = Color.Red
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SalesLineGraph(
    salesData: List<Float>,
    modifier: Modifier = Modifier
) {
    val maxValue = salesData.maxOrNull()?.takeIf { it > 0 } ?: 100f
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        
        if (salesData.size < 2) return@Canvas
        
        val stepX = width / (salesData.size - 1)
        
        // Draw grid lines
        for (i in 0..4) {
            val y = height * i / 4
            drawLine(
                color = Color.LightGray.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }
        
        // Draw the line graph
        val path = Path()
        salesData.forEachIndexed { index, value ->
            val x = index * stepX
            val y = height - (value / maxValue * height)
            
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        
        drawPath(
            path = path,
            color = Blue,
            style = Stroke(width = 3f)
        )
        
        // Draw data points
        salesData.forEachIndexed { index, value ->
            val x = index * stepX
            val y = height - (value / maxValue * height)
            
            // Outer circle
            drawCircle(
                color = Blue,
                radius = 8f,
                center = Offset(x, y)
            )
            // Inner circle
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun QuickStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(15.dp)) {
        Text(label, fontSize = 12.sp, color = Whitee.copy(alpha = 0.7f))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Whitee)
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreenBody()
}
