package com.example.pharmatrack.screens.superadmin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.UserManagementViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    viewModel: UserManagementViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedUsers by viewModel.selectedUsers.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var showBulkActionMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.selectedUser) {
        if (uiState.selectedUser != null) {
            showDetailDialog = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("User Management") },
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
                    if (selectedUsers.isNotEmpty()) {
                        Box {
                            IconButton(onClick = { showBulkActionMenu = true }) {
                                Badge(containerColor = Blue) {
                                    Text("${selectedUsers.size}")
                                }
                                Icon(Icons.Default.MoreVert, "Bulk Actions", tint = Whitee)
                            }
                            DropdownMenu(
                                expanded = showBulkActionMenu,
                                onDismissRequest = { showBulkActionMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Activate Selected") },
                                    leadingIcon = { Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50)) },
                                    onClick = {
                                        showBulkActionMenu = false
                                        viewModel.bulkActivate { success, _ ->
                                            // Handle result
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Deactivate Selected") },
                                    leadingIcon = { Icon(Icons.Default.Block, null, tint = Color(0xFFFF9800)) },
                                    onClick = {
                                        showBulkActionMenu = false
                                        viewModel.bulkDeactivate { _, _ -> }
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Delete Selected", color = Color(0xFFF44336)) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFF44336)) },
                                    onClick = {
                                        showBulkActionMenu = false
                                        viewModel.bulkDelete { _, _ -> }
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(Icons.Default.FilterList, "Filter", tint = Whitee)
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Blue,
                contentColor = Whitee
            ) {
                Icon(Icons.Default.PersonAdd, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add User")
            }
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
                value = uiState.searchQuery,
                onValueChange = { viewModel.searchUsers(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search users by name or email...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchUsers("") }) {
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

            // Summary Row
            UserSummaryRow(summary = uiState.summary)

            // Filter Chips
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.roleFilter == null && uiState.statusFilter == null,
                        onClick = {
                            viewModel.filterByRole(null)
                            viewModel.filterByStatus(null)
                        },
                        label = { Text("All") }
                    )
                }
                items(UserRole.values().toList()) { role ->
                    FilterChip(
                        selected = uiState.roleFilter == role,
                        onClick = { viewModel.filterByRole(if (uiState.roleFilter == role) null else role) },
                        label = { Text(role.displayName()) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // User List
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Blue)
                }
            } else if (uiState.filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.PersonOff,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No users found", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.filteredUsers, key = { it.userId }) { user ->
                        UserListCard(
                            user = user,
                            isSelected = user.userId in selectedUsers,
                            dateFormat = dateFormat,
                            onSelect = { viewModel.toggleUserSelection(user.userId) },
                            onClick = { viewModel.selectUser(user.userId) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    // Create User Dialog
    if (showCreateDialog) {
        CreateUserDialog(
            isLoading = uiState.isCreatingUser,
            onDismiss = { showCreateDialog = false },
            onCreate = { request ->
                viewModel.createUser(request) { success, _ ->
                    if (success) showCreateDialog = false
                }
            }
        )
    }

    // User Detail Dialog
    if (showDetailDialog && uiState.selectedUser != null) {
        UserDetailDialog(
            user = uiState.selectedUser!!,
            isLoading = uiState.isUpdatingUser,
            dateFormat = dateFormat,
            onDismiss = {
                showDetailDialog = false
                viewModel.clearSelection()
            },
            onUpdate = { request ->
                viewModel.updateUser(uiState.selectedUser!!.userId, request) { success, _ ->
                    if (success) {
                        showDetailDialog = false
                        viewModel.clearSelection()
                    }
                }
            },
            onSuspend = {
                viewModel.suspendUser(uiState.selectedUser!!.userId) { _, _ -> }
            },
            onActivate = {
                viewModel.activateUser(uiState.selectedUser!!.userId) { _, _ -> }
            },
            onDelete = {
                viewModel.deleteUser(uiState.selectedUser!!.userId) { success, _ ->
                    if (success) {
                        showDetailDialog = false
                        viewModel.clearSelection()
                    }
                }
            }
        )
    }

    // Filter Bottom Sheet
    if (showFilterSheet) {
        UserFilterSheet(
            currentRoleFilter = uiState.roleFilter,
            currentStatusFilter = uiState.statusFilter,
            onDismiss = { showFilterSheet = false },
            onApply = { role, status ->
                viewModel.filterByRole(role)
                viewModel.filterByStatus(status)
                showFilterSheet = false
            }
        )
    }
}

@Composable
private fun UserSummaryRow(summary: UserSummary) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Whitee)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryItem("Total", summary.totalUsers, Blue)
            SummaryItem("Active", summary.activeUsers, Color(0xFF4CAF50))
            SummaryItem("Inactive", summary.inactiveUsers, Color.Gray)
            SummaryItem("Suspended", summary.suspendedUsers, Color(0xFFF44336))
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$value",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserListCard(
    user: AdminUserModel,
    isSelected: Boolean,
    dateFormat: SimpleDateFormat,
    onSelect: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Blue.copy(alpha = 0.1f) else Whitee
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelect() }
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(getRoleColor(user.role).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    user.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = getRoleColor(user.role)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RoleBadge(role = user.role)
                }
                Text(
                    user.email,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                user.lastLogin?.let {
                    Text(
                        "Last login: ${dateFormat.format(Date(it))}",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            StatusBadge(status = user.status)
        }
    }
}

@Composable
private fun RoleBadge(role: UserRole) {
    val color = getRoleColor(role)
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            role.displayName(),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StatusBadge(status: UserStatus) {
    val (color, icon) = when (status) {
        UserStatus.ACTIVE -> Color(0xFF4CAF50) to Icons.Default.CheckCircle
        UserStatus.INACTIVE -> Color.Gray to Icons.Default.RemoveCircle
        UserStatus.SUSPENDED -> Color(0xFFF44336) to Icons.Default.Block
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(14.dp), tint = color)
            Spacer(modifier = Modifier.width(4.dp))
            Text(status.displayName(), fontSize = 11.sp, color = color)
        }
    }
}

private fun getRoleColor(role: UserRole): Color = when (role) {
    UserRole.SUPER_ADMIN -> Color(0xFF1A237E)
    UserRole.ADMIN -> Color(0xFF9C27B0)
    UserRole.MANAGER -> Blue
    UserRole.STAFF -> Color(0xFF4CAF50)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUserDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onCreate: (CreateUserRequest) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.STAFF) }
    var pharmacyId by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showRoleDropdown by remember { mutableStateOf(false) }

    val isValid = name.isNotBlank() && email.isNotBlank() && password.length >= 8 && password == confirmPassword

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            colors = CardDefaults.cardColors(containerColor = Whitee)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                TopAppBar(
                    title = { Text("Create New User") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, "Close")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Blue,
                        titleContentColor = Whitee,
                        navigationIconContentColor = Whitee
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name *") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Person, null) },
                            singleLine = true
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email *") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Email, null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Phone, null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true
                        )
                    }

                    item {
                        ExposedDropdownMenuBox(
                            expanded = showRoleDropdown,
                            onExpandedChange = { showRoleDropdown = it }
                        ) {
                            OutlinedTextField(
                                value = selectedRole.displayName(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Role *") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                leadingIcon = { Icon(Icons.Default.Badge, null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showRoleDropdown) }
                            )
                            ExposedDropdownMenu(
                                expanded = showRoleDropdown,
                                onDismissRequest = { showRoleDropdown = false }
                            ) {
                                UserRole.values().forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.displayName()) },
                                        onClick = {
                                            selectedRole = role
                                            showRoleDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = pharmacyId,
                            onValueChange = { pharmacyId = it },
                            label = { Text("Pharmacy ID (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Store, null) },
                            singleLine = true
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password *") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        null
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            supportingText = {
                                if (password.isNotEmpty() && password.length < 8) {
                                    Text("Password must be at least 8 characters", color = Color(0xFFF44336))
                                }
                            }
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm Password *") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                            supportingText = {
                                if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                                    Text("Passwords do not match", color = Color(0xFFF44336))
                                }
                            }
                        )
                    }
                }

                // Footer
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onCreate(
                                CreateUserRequest(
                                    name = name,
                                    email = email,
                                    phone = phone,
                                    password = password,
                                    role = selectedRole,
                                    pharmacyId = pharmacyId.takeIf { it.isNotBlank() }
                                )
                            )
                        },
                        enabled = isValid && !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Whitee,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.PersonAdd, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create User")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserDetailDialog(
    user: AdminUserModel,
    isLoading: Boolean,
    dateFormat: SimpleDateFormat,
    onDismiss: () -> Unit,
    onUpdate: (UpdateUserRequest) -> Unit,
    onSuspend: () -> Unit,
    onActivate: () -> Unit,
    onDelete: () -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var name by remember(user) { mutableStateOf(user.name) }
    var email by remember(user) { mutableStateOf(user.email) }
    var phone by remember(user) { mutableStateOf(user.phone) }
    var selectedRole by remember(user) { mutableStateOf(user.role) }
    var showRoleDropdown by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.8f),
            colors = CardDefaults.cardColors(containerColor = Whitee)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                TopAppBar(
                    title = { Text(if (isEditing) "Edit User" else "User Details") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, "Close")
                        }
                    },
                    actions = {
                        if (!isEditing) {
                            IconButton(onClick = { isEditing = true }) {
                                Icon(Icons.Default.Edit, "Edit")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = getRoleColor(user.role),
                        titleContentColor = Whitee,
                        navigationIconContentColor = Whitee,
                        actionIconContentColor = Whitee
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Avatar and Status
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(getRoleColor(user.role).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        user.name.take(2).uppercase(),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = getRoleColor(user.role)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                StatusBadge(status = user.status)
                            }
                        }
                    }

                    if (isEditing) {
                        item {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Person, null) }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Email, null) }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Phone, null) }
                            )
                        }
                        item {
                            ExposedDropdownMenuBox(
                                expanded = showRoleDropdown,
                                onExpandedChange = { showRoleDropdown = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedRole.displayName(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Role") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showRoleDropdown) }
                                )
                                ExposedDropdownMenu(
                                    expanded = showRoleDropdown,
                                    onDismissRequest = { showRoleDropdown = false }
                                ) {
                                    UserRole.values().forEach { role ->
                                        DropdownMenuItem(
                                            text = { Text(role.displayName()) },
                                            onClick = {
                                                selectedRole = role
                                                showRoleDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            DetailRow(icon = Icons.Default.Person, label = "Name", value = user.name)
                        }
                        item {
                            DetailRow(icon = Icons.Default.Email, label = "Email", value = user.email)
                        }
                        item {
                            DetailRow(icon = Icons.Default.Phone, label = "Phone", value = user.phone.ifBlank { "Not provided" })
                        }
                        item {
                            DetailRow(icon = Icons.Default.Badge, label = "Role", value = user.role.displayName())
                        }
                        item {
                            DetailRow(
                                icon = Icons.Default.Store,
                                label = "Pharmacy",
                                value = user.pharmacyName ?: "Not assigned"
                            )
                        }
                        item {
                            DetailRow(
                                icon = Icons.Default.Login,
                                label = "Last Login",
                                value = user.lastLogin?.let { dateFormat.format(Date(it)) } ?: "Never"
                            )
                        }
                        item {
                            DetailRow(
                                icon = Icons.Default.CalendarToday,
                                label = "Created",
                                value = dateFormat.format(Date(user.createdAt))
                            )
                        }
                    }

                    // Action Buttons
                    if (!isEditing) {
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                "Actions",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (user.status == UserStatus.ACTIVE) {
                                    OutlinedButton(
                                        onClick = onSuspend,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF9800))
                                    ) {
                                        Icon(Icons.Default.Block, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Suspend")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onActivate,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4CAF50))
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Activate")
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF44336))
                                ) {
                                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }

                // Footer
                if (isEditing) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { isEditing = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onUpdate(
                                    UpdateUserRequest(
                                        name = name.takeIf { it != user.name },
                                        email = email.takeIf { it != user.email },
                                        phone = phone.takeIf { it != user.phone },
                                        role = selectedRole.takeIf { it != user.role }
                                    )
                                )
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Whitee,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Save Changes")
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(Icons.Default.Warning, null, tint = Color(0xFFF44336)) },
            title = { Text("Delete User?") },
            text = { Text("Are you sure you want to delete ${user.name}? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            modifier = Modifier.size(20.dp),
            tint = Color.Gray
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserFilterSheet(
    currentRoleFilter: UserRole?,
    currentStatusFilter: UserStatus?,
    onDismiss: () -> Unit,
    onApply: (UserRole?, UserStatus?) -> Unit
) {
    var selectedRole by remember { mutableStateOf(currentRoleFilter) }
    var selectedStatus by remember { mutableStateOf(currentStatusFilter) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Whitee
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                "Filter Users",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("By Role", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedRole == null,
                        onClick = { selectedRole = null },
                        label = { Text("All Roles") }
                    )
                }
                items(UserRole.values().toList()) { role ->
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role.displayName()) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("By Status", fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All Statuses") }
                    )
                }
                items(UserStatus.values().toList()) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(status.displayName()) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = {
                    selectedRole = null
                    selectedStatus = null
                }) {
                    Text("Clear All")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onApply(selectedRole, selectedStatus) },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Apply Filters")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
