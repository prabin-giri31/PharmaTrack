package com.example.pharmatrack.screens.superadmin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pharmatrack.model.*
import com.example.pharmatrack.ui.theme.Blue
import com.example.pharmatrack.ui.theme.Whitee
import com.example.pharmatrack.viewModel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showResetDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccessMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("System Settings") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.hasChanges) {
                            showDiscardDialog = true
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Whitee)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A237E),
                    titleContentColor = Whitee
                ),
                actions = {
                    if (uiState.hasChanges) {
                        Badge(
                            containerColor = Color(0xFFFF9800),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Unsaved", fontSize = 10.sp)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.settings != null) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.RestartAlt, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset")
                        }
                        Button(
                            onClick = { viewModel.saveSettings() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Blue),
                            enabled = uiState.hasChanges && !uiState.isSaving
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Whitee,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save")
                        }
                    }
                }
            }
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
        } else if (uiState.settings == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Error, null, modifier = Modifier.size(64.dp), tint = Color.Red)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Failed to load settings")
                    Button(onClick = { viewModel.loadSettings() }) {
                        Text("Retry")
                    }
                }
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
                // General Settings
                item {
                    SettingsGroupCard(
                        title = "General Settings",
                        icon = Icons.Default.Settings,
                        iconTint = Blue
                    ) {
                        GeneralSettingsContent(
                            settings = uiState.settings!!,
                            onAppNameChange = { viewModel.updateAppName(it) },
                            onCurrencyChange = { viewModel.updateCurrency(it) },
                            onTimezoneChange = { viewModel.updateTimezone(it) },
                            onLanguageChange = { viewModel.updateLanguage(it) }
                        )
                    }
                }

                // Inventory Settings
                item {
                    SettingsGroupCard(
                        title = "Inventory Settings",
                        icon = Icons.Default.Inventory,
                        iconTint = Color(0xFF4CAF50)
                    ) {
                        InventorySettingsContent(
                            settings = uiState.settings!!,
                            onLowStockThresholdChange = { viewModel.updateLowStockThreshold(it) },
                            onStockAlertEnabledChange = { viewModel.updateStockAlertEnabled(it) },
                            onAutoReorderEnabledChange = { viewModel.updateAutoReorderEnabled(it) },
                            onReorderPointChange = { viewModel.updateReorderPoint(it) }
                        )
                    }
                }

                // Notification Settings
                item {
                    SettingsGroupCard(
                        title = "Notification Settings",
                        icon = Icons.Default.Notifications,
                        iconTint = Color(0xFF9C27B0)
                    ) {
                        NotificationSettingsContent(
                            settings = uiState.settings!!,
                            onEmailNotificationsChange = { viewModel.updateEmailNotifications(it) },
                            onSmsNotificationsChange = { viewModel.updateSmsNotifications(it) },
                            onPushNotificationsChange = { viewModel.updatePushNotifications(it) },
                            onEmailChange = { viewModel.updateNotificationEmail(it) },
                            onTestEmail = { viewModel.testEmailNotification() },
                            onTestSms = { viewModel.testSmsNotification() }
                        )
                    }
                }

                // Security Settings
                item {
                    SettingsGroupCard(
                        title = "Security Settings",
                        icon = Icons.Default.Security,
                        iconTint = Color(0xFFF44336)
                    ) {
                        SecuritySettingsContent(
                            settings = uiState.settings!!,
                            onTwoFactorAuthChange = { viewModel.updateTwoFactorAuth(it) },
                            onSessionTimeoutChange = { viewModel.updateSessionTimeout(it) },
                            onPasswordExpiryChange = { viewModel.updatePasswordExpiryDays(it) },
                            onMaxLoginAttemptsChange = { viewModel.updateMaxLoginAttempts(it) }
                        )
                    }
                }

                // Backup Settings
                item {
                    SettingsGroupCard(
                        title = "Backup Settings",
                        icon = Icons.Default.CloudUpload,
                        iconTint = Color(0xFF00BCD4)
                    ) {
                        BackupSettingsContent(
                            settings = uiState.settings!!,
                            onAutoBackupChange = { viewModel.updateAutoBackup(it) },
                            onBackupFrequencyChange = { viewModel.updateBackupFrequency(it) },
                            onBackupRetentionChange = { viewModel.updateBackupRetentionDays(it) },
                            onTriggerBackup = { showBackupDialog = true }
                        )
                    }
                }

                // System Settings
                item {
                    SettingsGroupCard(
                        title = "System Settings",
                        icon = Icons.Default.AdminPanelSettings,
                        iconTint = Color(0xFF607D8B)
                    ) {
                        SystemSettingsContent(
                            settings = uiState.settings!!,
                            onMaintenanceModeChange = { viewModel.updateMaintenanceMode(it) },
                            onDebugModeChange = { viewModel.updateDebugMode(it) },
                            onMaxUploadSizeChange = { viewModel.updateMaxUploadSize(it) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp)) // Space for bottom bar
                }
            }
        }
    }

    // Reset Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Default.Warning, null, tint = Color(0xFFFF9800)) },
            title = { Text("Reset to Default?") },
            text = { Text("This will reset all settings to their default values. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetToDefault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Backup Dialog
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            icon = { Icon(Icons.Default.CloudUpload, null, tint = Blue) },
            title = { Text("Trigger Backup?") },
            text = { Text("This will start a manual backup of all system data. This may take several minutes depending on data size.") },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupDialog = false
                        viewModel.triggerBackup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Start Backup")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Discard Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            icon = { Icon(Icons.Default.ExitToApp, null, tint = Color(0xFFF44336)) },
            title = { Text("Discard Changes?") },
            text = { Text("You have unsaved changes. Are you sure you want to leave? Your changes will be lost.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardChanges()
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep Editing")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Whitee),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = iconTint)
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun GeneralSettingsContent(
    settings: SystemSettings,
    onAppNameChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onTimezoneChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit
) {
    val currencies = listOf("PHP", "USD", "EUR", "GBP", "JPY")
    val timezones = listOf(
        "Asia/Manila", "Asia/Singapore", "America/New_York",
        "Europe/London", "Asia/Tokyo", "Australia/Sydney"
    )
    val languages = listOf("en", "fil", "zh", "ja", "ko")
    val languageLabels = mapOf(
        "en" to "English",
        "fil" to "Filipino",
        "zh" to "Chinese",
        "ja" to "Japanese",
        "ko" to "Korean"
    )

    OutlinedTextField(
        value = settings.appName,
        onValueChange = onAppNameChange,
        label = { Text("Application Name") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(8.dp)
    )

    Spacer(modifier = Modifier.height(12.dp))

    DropdownSetting(
        label = "Currency",
        currentValue = settings.currency,
        options = currencies,
        onValueChange = onCurrencyChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    DropdownSetting(
        label = "Timezone",
        currentValue = settings.timezone,
        options = timezones,
        onValueChange = onTimezoneChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    DropdownSetting(
        label = "Language",
        currentValue = languageLabels[settings.language] ?: settings.language,
        options = languages.map { languageLabels[it] ?: it },
        onValueChange = { label ->
            val code = languageLabels.entries.find { it.value == label }?.key ?: label
            onLanguageChange(code)
        }
    )
}

@Composable
private fun InventorySettingsContent(
    settings: SystemSettings,
    onLowStockThresholdChange: (Int) -> Unit,
    onStockAlertEnabledChange: (Boolean) -> Unit,
    onAutoReorderEnabledChange: (Boolean) -> Unit,
    onReorderPointChange: (Int) -> Unit
) {
    SwitchSetting(
        title = "Low Stock Alerts",
        description = "Get notified when stock falls below threshold",
        checked = settings.stockAlertEnabled,
        onCheckedChange = onStockAlertEnabledChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Low Stock Threshold",
        value = settings.lowStockThreshold,
        onValueChange = onLowStockThresholdChange,
        enabled = settings.stockAlertEnabled,
        suffix = "units"
    )

    Spacer(modifier = Modifier.height(12.dp))

    SwitchSetting(
        title = "Automatic Reorder",
        description = "Auto-generate purchase orders when stock is low",
        checked = settings.autoReorderEnabled,
        onCheckedChange = onAutoReorderEnabledChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Reorder Point",
        value = settings.reorderPoint,
        onValueChange = onReorderPointChange,
        enabled = settings.autoReorderEnabled,
        suffix = "units"
    )
}

@Composable
private fun NotificationSettingsContent(
    settings: SystemSettings,
    onEmailNotificationsChange: (Boolean) -> Unit,
    onSmsNotificationsChange: (Boolean) -> Unit,
    onPushNotificationsChange: (Boolean) -> Unit,
    onEmailChange: (String) -> Unit,
    onTestEmail: () -> Unit,
    onTestSms: () -> Unit
) {
    SwitchSetting(
        title = "Email Notifications",
        description = "Receive notifications via email",
        checked = settings.emailNotifications,
        onCheckedChange = onEmailNotificationsChange
    )

    if (settings.emailNotifications) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = settings.notificationEmail,
                onValueChange = onEmailChange,
                label = { Text("Notification Email") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onTestEmail) {
                Icon(Icons.Default.Send, "Test", tint = Blue)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    SwitchSetting(
        title = "SMS Notifications",
        description = "Receive notifications via SMS",
        checked = settings.smsNotifications,
        onCheckedChange = onSmsNotificationsChange,
        action = if (settings.smsNotifications) {
            { IconButton(onClick = onTestSms) { Icon(Icons.Default.Send, "Test SMS", tint = Blue) } }
        } else null
    )

    Spacer(modifier = Modifier.height(12.dp))

    SwitchSetting(
        title = "Push Notifications",
        description = "Receive notifications on device",
        checked = settings.pushNotifications,
        onCheckedChange = onPushNotificationsChange
    )
}

@Composable
private fun SecuritySettingsContent(
    settings: SystemSettings,
    onTwoFactorAuthChange: (Boolean) -> Unit,
    onSessionTimeoutChange: (Int) -> Unit,
    onPasswordExpiryChange: (Int) -> Unit,
    onMaxLoginAttemptsChange: (Int) -> Unit
) {
    SwitchSetting(
        title = "Two-Factor Authentication",
        description = "Require 2FA for all admin accounts",
        checked = settings.twoFactorAuthEnabled,
        onCheckedChange = onTwoFactorAuthChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Session Timeout",
        value = settings.sessionTimeoutMinutes,
        onValueChange = onSessionTimeoutChange,
        suffix = "minutes"
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Password Expiry",
        value = settings.passwordExpiryDays,
        onValueChange = onPasswordExpiryChange,
        suffix = "days"
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Max Login Attempts",
        value = settings.maxLoginAttempts,
        onValueChange = onMaxLoginAttemptsChange,
        suffix = "attempts"
    )
}

@Composable
private fun BackupSettingsContent(
    settings: SystemSettings,
    onAutoBackupChange: (Boolean) -> Unit,
    onBackupFrequencyChange: (BackupFrequency) -> Unit,
    onBackupRetentionChange: (Int) -> Unit,
    onTriggerBackup: () -> Unit
) {
    SwitchSetting(
        title = "Automatic Backup",
        description = "Automatically backup data on schedule",
        checked = settings.autoBackup,
        onCheckedChange = onAutoBackupChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    if (settings.autoBackup) {
        Text("Backup Frequency", fontSize = 14.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackupFrequency.values().forEach { frequency ->
                FilterChip(
                    selected = settings.backupFrequency == frequency,
                    onClick = { onBackupFrequencyChange(frequency) },
                    label = { Text(frequency.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    NumberInputSetting(
        label = "Backup Retention",
        value = settings.backupRetentionDays,
        onValueChange = onBackupRetentionChange,
        suffix = "days"
    )

    Spacer(modifier = Modifier.height(12.dp))

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Last Backup", fontWeight = FontWeight.Medium)
                Text(
                    if ((settings.lastBackupTime ?: 0L) > 0) {
                        java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(settings.lastBackupTime!!))
                    } else "Never",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Button(
                onClick = onTriggerBackup,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Backup Now")
            }
        }
    }
}

@Composable
private fun SystemSettingsContent(
    settings: SystemSettings,
    onMaintenanceModeChange: (Boolean) -> Unit,
    onDebugModeChange: (Boolean) -> Unit,
    onMaxUploadSizeChange: (Int) -> Unit
) {
    SwitchSetting(
        title = "Maintenance Mode",
        description = "Temporarily disable access for maintenance",
        checked = settings.maintenanceMode,
        onCheckedChange = onMaintenanceModeChange,
        isDangerous = true
    )

    if (settings.maintenanceMode) {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFFF9800))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "System is in maintenance mode. Regular users cannot access the app.",
                    fontSize = 12.sp,
                    color = Color(0xFFE65100)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    SwitchSetting(
        title = "Debug Mode",
        description = "Enable detailed logging for troubleshooting",
        checked = settings.debugMode,
        onCheckedChange = onDebugModeChange
    )

    Spacer(modifier = Modifier.height(12.dp))

    NumberInputSetting(
        label = "Max Upload Size",
        value = settings.maxUploadSizeMB,
        onValueChange = onMaxUploadSizeChange,
        suffix = "MB"
    )
}

@Composable
private fun SwitchSetting(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDangerous: Boolean = false,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 12.sp, color = Color.Gray)
        }
        if (action != null) {
            action()
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = if (isDangerous) {
                SwitchDefaults.colors(
                    checkedThumbColor = Whitee,
                    checkedTrackColor = Color(0xFFF44336)
                )
            } else {
                SwitchDefaults.colors(
                    checkedThumbColor = Whitee,
                    checkedTrackColor = Blue
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownSetting(
    label: String,
    currentValue: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = currentValue,
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(8.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun NumberInputSetting(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    suffix: String = "",
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { newValue ->
            newValue.toIntOrNull()?.let { onValueChange(it) }
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            if (suffix.isNotEmpty()) {
                Text(suffix, color = Color.Gray, fontSize = 12.sp)
            }
        }
    )
}
