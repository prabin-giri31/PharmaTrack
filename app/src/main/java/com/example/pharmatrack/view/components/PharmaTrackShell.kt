package com.example.pharmatrack.view.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.R
import com.example.pharmatrack.ui.theme.Black
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.view.HomeScreen
import com.example.pharmatrack.view.Inventory
import com.example.pharmatrack.view.Items
import com.example.pharmatrack.view.Sales
import com.example.pharmatrack.view.Purchase
import com.example.pharmatrack.view.VendorDirectoryScreen
import com.example.pharmatrack.view.BillsDashboardActivity
import com.example.pharmatrack.view.AdminOverviewActivity
import com.example.pharmatrack.view.WarehouseScreen
import com.example.pharmatrack.view.ProfileSettingsScreen
import com.example.pharmatrack.viewmodel.NotificationViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmaTrackShell(
    title: String,
    currentModule: String = "",
    currentRoute: String = "",
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    val username = user?.email?.substringBefore("@") ?: "Pharmacist"
    
    var showSearchDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    
    // Use NotificationViewModel for real-time notification count
    val notificationViewModel: NotificationViewModel = viewModel()
    val unreadCount by notificationViewModel.unreadCount.collectAsState()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = Whitee
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // User Profile Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Blue)
                            .padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Whitee),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Blue, modifier = Modifier.size(40.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = username, color = Whitee, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.Green))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Online", color = Whitee.copy(alpha = 0.8f), fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Navigation Items
                    DrawerSectionNonColumn(title = "Main") {
                        DrawerItemNonColumn(icon = Icons.Default.Home, label = "Dashboard", onClick = {
                            context.startActivity(Intent(context, HomeScreen::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Inventory") {
                        DrawerItemNonColumn(icon = Icons.Default.ShoppingCart, label = "Inventory", onClick = {
                            context.startActivity(Intent(context, Inventory::class.java))
                            scope.launch { drawerState.close() }
                        })
                        DrawerItemNonColumn(icon = Icons.AutoMirrored.Filled.List, label = "Items Catalog", onClick = {
                            context.startActivity(Intent(context, Items::class.java))
                            scope.launch { drawerState.close() }
                        })
                        DrawerItemNonColumn(icon = Icons.Default.Warehouse, label = "Warehouses", onClick = {
                            context.startActivity(Intent(context, WarehouseScreen::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Sales") {
                        DrawerItemNonColumn(icon = Icons.Default.PointOfSale, label = "Sales", onClick = {
                            context.startActivity(Intent(context, Sales::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Purchase") {
                        DrawerItemNonColumn(icon = Icons.Default.ShoppingBasket, label = "Purchase", onClick = {
                            context.startActivity(Intent(context, Purchase::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Payables") {
                        DrawerItemNonColumn(icon = Icons.Default.Receipt, label = "Payables", onClick = {
                            context.startActivity(Intent(context, BillsDashboardActivity::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Operations") {
                        DrawerItemNonColumn(icon = Icons.Default.Refresh, label = "Stock Movements", onClick = {
                            Toast.makeText(context, "Coming soon", Toast.LENGTH_SHORT).show()
                            scope.launch { drawerState.close() }
                        })
                        DrawerItemNonColumn(icon = Icons.Default.Person, label = "Suppliers", onClick = {
                            context.startActivity(Intent(context, VendorDirectoryScreen::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    DrawerSectionNonColumn(title = "Administration") {
                        DrawerItemNonColumn(icon = Icons.Default.AdminPanelSettings, label = "SuperAdmin", onClick = {
                            context.startActivity(Intent(context, AdminOverviewActivity::class.java))
                            scope.launch { drawerState.close() }
                        })
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    
                    DrawerItemNonColumn(icon = Icons.Default.Settings, label = "Settings", onClick = {
                        context.startActivity(Intent(context, ProfileSettingsScreen::class.java))
                        scope.launch { drawerState.close() }
                    })
                    DrawerItemNonColumn(icon = Icons.Default.ExitToApp, label = "Logout", onClick = {
                        FirebaseAuth.getInstance().signOut()
                        context.startActivity(Intent(context, com.example.pharmatrack.view.Login::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                    })
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.logo),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                if (currentModule.isNotEmpty()) {
                                    Text(text = currentModule, fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        // Status Chip
                        Surface(
                            color = Color.Green.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.Green))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Live Sync", fontSize = 10.sp, color = Color.Green, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = { showSearchDialog = true }) { 
                            Icon(Icons.Default.Search, contentDescription = "Search") 
                        }
                        IconButton(onClick = { showNotificationsDialog = true }) { 
                            BadgedBox(
                                badge = { 
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") } 
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Whitee,
                        titleContentColor = Black
                    )
                )
            },
            content = content
        )
    }
    
    // Search Dialog
    if (showSearchDialog) {
        SearchDialog(onDismiss = { showSearchDialog = false })
    }
    
    // Notifications Dialog
    if (showNotificationsDialog) {
        NotificationsDialog(
            viewModel = notificationViewModel,
            onDismiss = { showNotificationsDialog = false }
        )
    }
}

@Composable
fun SearchDialog(onDismiss: () -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text("Search", fontWeight = FontWeight.Bold) 
        },
        text = {
            Column {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search items, orders, vendors...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Quick Links", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SuggestionChip(
                        onClick = { 
                            context.startActivity(Intent(context, Items::class.java))
                            onDismiss()
                        },
                        label = { Text("Items") }
                    )
                    SuggestionChip(
                        onClick = { 
                            context.startActivity(Intent(context, VendorDirectoryScreen::class.java))
                            onDismiss()
                        },
                        label = { Text("Vendors") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (searchQuery.isNotBlank()) {
                        Toast.makeText(context, "Searching for: $searchQuery", Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("Search") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NotificationsDialog(
    viewModel: NotificationViewModel,
    onDismiss: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", fontWeight = FontWeight.Bold)
                if (notifications.isNotEmpty()) {
                    Badge { Text("${notifications.size}") }
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Blue)
                    }
                } else if (notifications.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No notifications", color = Color.Gray)
                        }
                    }
                } else {
                    notifications.take(5).forEach { notification ->
                        val timeAgo = getRelativeTime(notification.createdAt)
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (notification.isRead) Color(0xFFF5F5F5) else Color(0xFFE3F2FD)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(notification.title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text(timeAgo, fontSize = 10.sp, color = Color.Gray)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(notification.message, fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.markAllAsRead()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("Mark All Read") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun getRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    return when {
        diff < 60 * 1000 -> "Just now"
        diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)}m ago"
        diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)}h ago"
        diff < 7 * 24 * 60 * 60 * 1000 -> "${diff / (24 * 60 * 60 * 1000)}d ago"
        else -> "${diff / (7 * 24 * 60 * 60 * 1000)}w ago"
    }
}

@Composable
fun DrawerSectionNonColumn(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )
        content()
    }
}

@Composable
fun DrawerItemNonColumn(icon: ImageVector, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(text = label) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = Black,
            unselectedTextColor = Black
        )
    )
}

@Composable
fun ColumnScope.DrawerSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )
        content()
    }
}

@Composable
fun ColumnScope.DrawerItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(text = label) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = Black,
            unselectedTextColor = Black
        )
    )
}
