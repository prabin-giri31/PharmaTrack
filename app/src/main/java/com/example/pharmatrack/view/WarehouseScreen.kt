package com.example.pharmatrack.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.model.WarehouseModel
import com.example.pharmatrack.repository.WarehouseRepoImpl
import com.example.pharmatrack.ui.theme.*
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.WarehouseViewModel

class WarehouseScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    title = "Warehouses",
                    currentModule = "Inventory"
                ) { padding ->
                    WarehouseContent(padding)
                }
            }
        }
    }
}

class WarehouseViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return WarehouseViewModel(WarehouseRepoImpl()) as T
    }
}

@Composable
fun WarehouseContent(padding: PaddingValues) {
    val viewModel: WarehouseViewModel = viewModel(factory = WarehouseViewModelFactory())
    val warehouses by viewModel.warehouses.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Blue
            ) {
                Icon(Icons.Default.Add, "Add Warehouse", tint = Color.White)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(innerPadding)
                .background(Gray)
                .padding(16.dp)
        ) {
            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Blue),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryItem("Total", "${warehouses.size}", Whitee)
                    SummaryItem("Active", "${warehouses.count { it.isActive }}", Color.Green)
                    SummaryItem("Capacity", "${warehouses.sumOf { it.capacity }}", Whitee)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Your Warehouses",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Blue)
                }
            } else if (warehouses.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Warehouse,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No warehouses found",
                            color = Color.Gray,
                            fontSize = 16.sp
                        )
                        Text(
                            "Tap + to add your first warehouse",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(warehouses) { warehouse ->
                        WarehouseCard(warehouse)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWarehouseDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, location, capacity ->
                val newWarehouse = WarehouseModel(
                    name = name,
                    location = location,
                    capacity = capacity,
                    usedCapacity = 0,
                    isActive = true
                )
                viewModel.addWarehouse(newWarehouse) { success, _ ->
                    if (success) {
                        showAddDialog = false
                    }
                }
            }
        )
    }
}

@Composable
fun SummaryItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = Whitee.copy(alpha = 0.7f))
    }
}

@Composable
fun WarehouseCard(warehouse: WarehouseModel) {
    val usagePercent = if (warehouse.capacity > 0) {
        (warehouse.usedCapacity.toFloat() / warehouse.capacity * 100).toInt()
    } else {
        0
    }
    val usageColor = when {
        usagePercent >= 90 -> Color.Red
        usagePercent >= 70 -> Color(0xFFFF9800)
        else -> Color.Green
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        shape = RoundedCornerShape(12.dp)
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(Blue.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Warehouse, null, tint = Blue)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(warehouse.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(warehouse.location, color = Color.Gray, fontSize = 12.sp)
                    }
                }
                Surface(
                    color = if (warehouse.isActive) Color.Green.copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        if (warehouse.isActive) "Active" else "Inactive",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = if (warehouse.isActive) Color.Green else Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Capacity bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Capacity Usage", fontSize = 12.sp, color = Color.Gray)
                    Text("$usagePercent%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = usageColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { warehouse.usedCapacity.toFloat() / warehouse.capacity },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = usageColor,
                    trackColor = Color.LightGray,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${warehouse.usedCapacity} / ${warehouse.capacity} units",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun AddWarehouseDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, location: String, capacity: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Warehouse") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Warehouse Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter { c -> c.isDigit() } },
                    label = { Text("Capacity (units)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cap = capacity.toIntOrNull() ?: 0
                    if (name.isNotBlank() && location.isNotBlank() && cap > 0) {
                        onAdd(name, location, cap)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
