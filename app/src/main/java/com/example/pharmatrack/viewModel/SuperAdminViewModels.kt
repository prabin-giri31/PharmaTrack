package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pharmatrack.model.*
import com.example.pharmatrack.model.DashboardUiState as SuperAdminDashboardUiState
import com.example.pharmatrack.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SuperAdmin ViewModels
 */

// ==================== DASHBOARD VIEWMODEL ====================

class SuperAdminDashboardViewModel(
    private val dashboardRepo: SuperAdminDashboardRepo = SuperAdminDashboardRepoImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminDashboardUiState())
    val uiState: StateFlow<SuperAdminDashboardUiState> = _uiState.asStateFlow()

    private val _alerts = MutableStateFlow<List<SystemAlert>>(emptyList())
    val alerts: StateFlow<List<SystemAlert>> = _alerts.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            dashboardRepo.getDashboardStats { stats, error ->
                if (stats != null) {
                    _uiState.update { it.copy(stats = stats, isLoading = false) }
                    loadChartData()
                    loadAlerts()
                } else {
                    _uiState.update { it.copy(error = error, isLoading = false) }
                }
            }
        }
    }

    fun loadChartData(days: Int = 30) {
        viewModelScope.launch {
            dashboardRepo.getChartData(days) { chartData, _ ->
                if (chartData != null) {
                    _uiState.update { it.copy(chartData = chartData) }
                }
            }
        }
    }

    fun loadAlerts() {
        viewModelScope.launch {
            dashboardRepo.getAlerts { alertList, _ ->
                if (alertList != null) {
                    _alerts.value = alertList
                }
            }
        }
    }

    fun refreshDashboard() {
        _uiState.update { it.copy(isRefreshing = true) }

        viewModelScope.launch {
            dashboardRepo.refreshDashboard { stats, error ->
                if (stats != null) {
                    _uiState.update { it.copy(stats = stats, isRefreshing = false) }
                } else {
                    _uiState.update { it.copy(error = error, isRefreshing = false) }
                }
            }
        }
    }

    fun markAlertRead(alertId: String) {
        viewModelScope.launch {
            dashboardRepo.markAlertRead(alertId) { success, _ ->
                if (success) {
                    _alerts.update { list ->
                        list.map { if (it.id == alertId) it.copy(isRead = true) else it }
                    }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

// ==================== USER MANAGEMENT VIEWMODEL ====================

class UserManagementViewModel(
    private val userRepo: UserManagementRepo = UserManagementRepoImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserManagementUiState())
    val uiState: StateFlow<UserManagementUiState> = _uiState.asStateFlow()

    private val _selectedUsers = MutableStateFlow<Set<String>>(emptySet())
    val selectedUsers: StateFlow<Set<String>> = _selectedUsers.asStateFlow()

    init {
        loadUsers()
    }

    fun loadUsers() {
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            userRepo.getAllUsers { users, error ->
                if (users != null) {
                    _uiState.update {
                        it.copy(
                            users = users,
                            filteredUsers = applyFilters(users, it.searchQuery, it.roleFilter, it.statusFilter),
                            isLoading = false
                        )
                    }
                    loadSummary()
                } else {
                    _uiState.update { it.copy(error = error, isLoading = false) }
                }
            }
        }
    }

    fun loadSummary() {
        viewModelScope.launch {
            userRepo.getUserSummary { summary, _ ->
                if (summary != null) {
                    _uiState.update { it.copy(summary = summary) }
                }
            }
        }
    }

    fun searchUsers(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                filteredUsers = applyFilters(it.users, query, it.roleFilter, it.statusFilter)
            )
        }
    }

    fun filterByRole(role: UserRole?) {
        _uiState.update {
            it.copy(
                roleFilter = role,
                filteredUsers = applyFilters(it.users, it.searchQuery, role, it.statusFilter)
            )
        }
    }

    fun filterByStatus(status: UserStatus?) {
        _uiState.update {
            it.copy(
                statusFilter = status,
                filteredUsers = applyFilters(it.users, it.searchQuery, it.roleFilter, status)
            )
        }
    }

    private fun applyFilters(
        users: List<AdminUserModel>,
        query: String,
        role: UserRole?,
        status: UserStatus?
    ): List<AdminUserModel> {
        return users.filter { user ->
            val matchesQuery = query.isBlank() ||
                user.name.contains(query, ignoreCase = true) ||
                user.email.contains(query, ignoreCase = true)
            val matchesRole = role == null || user.role == role
            val matchesStatus = status == null || user.status == status
            matchesQuery && matchesRole && matchesStatus
        }
    }

    fun selectUser(userId: String) {
        viewModelScope.launch {
            userRepo.getUserById(userId) { user, _ ->
                _uiState.update { it.copy(selectedUser = user) }
            }
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedUser = null) }
    }

    fun createUser(request: CreateUserRequest, onComplete: (Boolean, String?) -> Unit) {
        _uiState.update { it.copy(isCreatingUser = true) }

        viewModelScope.launch {
            userRepo.createUser(request) { user, error ->
                if (user != null) {
                    _uiState.update {
                        val newUsers = it.users + user
                        it.copy(
                            users = newUsers,
                            filteredUsers = applyFilters(newUsers, it.searchQuery, it.roleFilter, it.statusFilter),
                            isCreatingUser = false
                        )
                    }
                    loadSummary()
                    onComplete(true, null)
                } else {
                    _uiState.update { it.copy(isCreatingUser = false, error = error) }
                    onComplete(false, error)
                }
            }
        }
    }

    fun updateUser(userId: String, request: UpdateUserRequest, onComplete: (Boolean, String?) -> Unit) {
        _uiState.update { it.copy(isUpdatingUser = true) }

        viewModelScope.launch {
            userRepo.updateUser(userId, request) { user, error ->
                if (user != null) {
                    _uiState.update {
                        val newUsers = it.users.map { u -> if (u.userId == userId) user else u }
                        it.copy(
                            users = newUsers,
                            filteredUsers = applyFilters(newUsers, it.searchQuery, it.roleFilter, it.statusFilter),
                            selectedUser = user,
                            isUpdatingUser = false
                        )
                    }
                    loadSummary()
                    onComplete(true, null)
                } else {
                    _uiState.update { it.copy(isUpdatingUser = false, error = error) }
                    onComplete(false, error)
                }
            }
        }
    }

    fun suspendUser(userId: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            userRepo.suspendUser(userId) { user, error ->
                if (user != null) {
                    _uiState.update {
                        val newUsers = it.users.map { u -> if (u.userId == userId) user else u }
                        it.copy(
                            users = newUsers,
                            filteredUsers = applyFilters(newUsers, it.searchQuery, it.roleFilter, it.statusFilter),
                            selectedUser = if (it.selectedUser?.userId == userId) user else it.selectedUser
                        )
                    }
                    loadSummary()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun activateUser(userId: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            userRepo.activateUser(userId) { user, error ->
                if (user != null) {
                    _uiState.update {
                        val newUsers = it.users.map { u -> if (u.userId == userId) user else u }
                        it.copy(
                            users = newUsers,
                            filteredUsers = applyFilters(newUsers, it.searchQuery, it.roleFilter, it.statusFilter),
                            selectedUser = if (it.selectedUser?.userId == userId) user else it.selectedUser
                        )
                    }
                    loadSummary()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun deleteUser(userId: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            userRepo.deleteUser(userId) { success, error ->
                if (success) {
                    _uiState.update {
                        val newUsers = it.users.filter { u -> u.userId != userId }
                        it.copy(
                            users = newUsers,
                            filteredUsers = applyFilters(newUsers, it.searchQuery, it.roleFilter, it.statusFilter),
                            selectedUser = if (it.selectedUser?.userId == userId) null else it.selectedUser
                        )
                    }
                    loadSummary()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    // Bulk operations
    fun toggleUserSelection(userId: String) {
        _selectedUsers.update { selected ->
            if (userId in selected) selected - userId else selected + userId
        }
    }

    fun selectAllUsers() {
        _selectedUsers.value = _uiState.value.filteredUsers.map { it.userId }.toSet()
    }

    fun clearAllSelections() {
        _selectedUsers.value = emptySet()
    }

    fun bulkActivate(onComplete: (Boolean, String?) -> Unit) {
        val ids = _selectedUsers.value.toList()
        if (ids.isEmpty()) {
            onComplete(false, "No users selected")
            return
        }

        viewModelScope.launch {
            userRepo.bulkActivate(ids) { success, error ->
                if (success) {
                    loadUsers()
                    clearAllSelections()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun bulkDeactivate(onComplete: (Boolean, String?) -> Unit) {
        val ids = _selectedUsers.value.toList()
        if (ids.isEmpty()) {
            onComplete(false, "No users selected")
            return
        }

        viewModelScope.launch {
            userRepo.bulkDeactivate(ids) { success, error ->
                if (success) {
                    loadUsers()
                    clearAllSelections()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun bulkDelete(onComplete: (Boolean, String?) -> Unit) {
        val ids = _selectedUsers.value.toList()
        if (ids.isEmpty()) {
            onComplete(false, "No users selected")
            return
        }

        viewModelScope.launch {
            userRepo.bulkDelete(ids) { success, error ->
                if (success) {
                    loadUsers()
                    clearAllSelections()
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

// ==================== ACTIVITY VIEWMODEL ====================

class ActivityViewModel(
    private val activityRepo: ActivityLogRepo = ActivityLogRepoImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityLogsUiState())
    val uiState: StateFlow<ActivityLogsUiState> = _uiState.asStateFlow()

    private var currentPage = 1
    private val pageSize = 20

    init {
        loadActivities()
        loadSummary()
    }

    fun loadActivities() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        currentPage = 1

        viewModelScope.launch {
            activityRepo.getActivities(currentPage, pageSize, _uiState.value.filter) { result, error ->
                if (result != null) {
                    _uiState.update {
                        it.copy(activities = result, isLoading = false)
                    }
                } else {
                    _uiState.update { it.copy(error = error, isLoading = false) }
                }
            }
        }
    }

    fun loadMoreActivities() {
        if (!_uiState.value.activities.hasMore || _uiState.value.isLoading) return

        currentPage++
        viewModelScope.launch {
            activityRepo.getActivities(currentPage, pageSize, _uiState.value.filter) { result, error ->
                if (result != null) {
                    _uiState.update {
                        it.copy(
                            activities = PaginatedActivities(
                                activities = it.activities.activities + result.activities,
                                totalCount = result.totalCount,
                                currentPage = result.currentPage,
                                totalPages = result.totalPages,
                                hasMore = result.hasMore
                            )
                        )
                    }
                }
            }
        }
    }

    fun loadSummary() {
        viewModelScope.launch {
            activityRepo.getActivitySummary { summary, _ ->
                if (summary != null) {
                    _uiState.update { it.copy(summary = summary) }
                }
            }
        }
    }

    fun updateFilter(filter: ActivityFilter) {
        _uiState.update { it.copy(filter = filter) }
        loadActivities()
    }

    fun filterByUser(userId: String?) {
        updateFilter(_uiState.value.filter.copy(userId = userId))
    }

    fun filterByModule(module: SystemModule?) {
        updateFilter(_uiState.value.filter.copy(module = module))
    }

    fun filterByAction(action: ActivityAction?) {
        updateFilter(_uiState.value.filter.copy(action = action))
    }

    fun filterByDateRange(startDate: Long?, endDate: Long?) {
        updateFilter(_uiState.value.filter.copy(startDate = startDate, endDate = endDate))
    }

    fun searchActivities(query: String) {
        updateFilter(_uiState.value.filter.copy(searchQuery = query))
    }

    fun clearFilters() {
        updateFilter(ActivityFilter())
    }

    fun selectActivity(activityId: String) {
        viewModelScope.launch {
            activityRepo.getActivityById(activityId) { activity, _ ->
                _uiState.update { it.copy(selectedActivity = activity) }
            }
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedActivity = null) }
    }

    fun exportActivities(format: String, onComplete: (String?, String?) -> Unit) {
        _uiState.update { it.copy(isExporting = true) }

        viewModelScope.launch {
            activityRepo.exportActivities(_uiState.value.filter, format) { path, error ->
                _uiState.update { it.copy(isExporting = false) }
                onComplete(path, error)
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

// ==================== SETTINGS VIEWMODEL ====================

class SettingsViewModel(
    private val settingsRepo: SystemSettingsRepo = SystemSettingsRepoImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            settingsRepo.getSettings { settings, error ->
                if (settings != null) {
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            originalSettings = settings,
                            isLoading = false,
                            hasChanges = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(error = error, isLoading = false) }
                }
            }
        }
    }

    fun updateSettings(newSettings: SystemSettings) {
        _uiState.update {
            it.copy(
                settings = newSettings,
                hasChanges = newSettings != it.originalSettings
            )
        }
    }

    // Convenience methods for individual settings
    fun updateAppName(name: String) {
        updateSettings(_uiState.value.settings.copy(appName = name))
    }

    fun updateCurrency(currency: String, symbol: String = "") {
        if (symbol.isNotEmpty()) {
            updateSettings(_uiState.value.settings.copy(currency = currency, currencySymbol = symbol))
        } else {
            updateSettings(_uiState.value.settings.copy(currency = currency))
        }
    }

    fun updateTimezone(timezone: String) {
        updateSettings(_uiState.value.settings.copy(timezone = timezone))
    }

    fun updateLanguage(language: String) {
        updateSettings(_uiState.value.settings.copy(language = language))
    }

    fun updateLowStockThreshold(threshold: Int) {
        updateSettings(_uiState.value.settings.copy(lowStockThreshold = threshold))
    }

    fun updateCriticalStockThreshold(threshold: Int) {
        updateSettings(_uiState.value.settings.copy(criticalStockThreshold = threshold))
    }

    fun updateStockAlertEnabled(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(stockAlertEnabled = enabled))
    }

    fun updateAutoReorderEnabled(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(autoReorderEnabled = enabled))
    }

    fun updateReorderPoint(point: Int) {
        updateSettings(_uiState.value.settings.copy(reorderPoint = point))
    }

    fun toggleEmailNotifications(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(emailNotifications = enabled))
    }

    fun updateEmailNotifications(enabled: Boolean) = toggleEmailNotifications(enabled)

    fun toggleSmsNotifications(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(smsNotifications = enabled))
    }

    fun updateSmsNotifications(enabled: Boolean) = toggleSmsNotifications(enabled)

    fun togglePushNotifications(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(pushNotifications = enabled))
    }

    fun updatePushNotifications(enabled: Boolean) = togglePushNotifications(enabled)

    fun updateNotificationEmail(email: String) {
        updateSettings(_uiState.value.settings.copy(notificationEmail = email))
    }

    fun toggleLowStockAlerts(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(lowStockAlerts = enabled))
    }

    fun toggleExpiryAlerts(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(expiryAlerts = enabled))
    }

    fun updateSessionTimeout(minutes: Int) {
        updateSettings(_uiState.value.settings.copy(sessionTimeout = minutes))
    }

    fun toggleTwoFactor(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(requireTwoFactor = enabled))
    }

    fun updateTwoFactorAuth(enabled: Boolean) = toggleTwoFactor(enabled)

    fun updatePasswordMinLength(length: Int) {
        updateSettings(_uiState.value.settings.copy(passwordMinLength = length))
    }

    fun updatePasswordExpiryDays(days: Int) {
        updateSettings(_uiState.value.settings.copy(passwordExpiryDays = days))
    }

    fun updateMaxLoginAttempts(attempts: Int) {
        updateSettings(_uiState.value.settings.copy(maxLoginAttempts = attempts))
    }

    fun updateBackupFrequency(frequency: BackupFrequency) {
        updateSettings(_uiState.value.settings.copy(backupFrequency = frequency))
    }

    fun toggleAutoBackup(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(autoBackup = enabled))
    }

    fun updateAutoBackup(enabled: Boolean) = toggleAutoBackup(enabled)

    fun updateBackupRetentionDays(days: Int) {
        updateSettings(_uiState.value.settings.copy(backupRetentionDays = days))
    }

    fun toggleMaintenanceMode(enabled: Boolean, message: String? = null) {
        val newMessage = message ?: _uiState.value.settings.maintenanceMessage
        updateSettings(_uiState.value.settings.copy(maintenanceMode = enabled, maintenanceMessage = newMessage))
    }

    fun updateMaintenanceMode(enabled: Boolean) = toggleMaintenanceMode(enabled)

    fun toggleDebugMode(enabled: Boolean) {
        updateSettings(_uiState.value.settings.copy(debugMode = enabled))
    }

    fun updateDebugMode(enabled: Boolean) = toggleDebugMode(enabled)

    fun updateMaxUploadSize(sizeMB: Int) {
        updateSettings(_uiState.value.settings.copy(maxUploadSizeMB = sizeMB))
    }

    fun setExpandedGroup(group: SettingsGroup?) {
        _uiState.update { it.copy(expandedGroup = group) }
    }

    fun saveSettings(onComplete: (Boolean, String?) -> Unit) {
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            settingsRepo.updateSettings(_uiState.value.settings) { settings, error ->
                if (settings != null) {
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            originalSettings = settings,
                            isSaving = false,
                            hasChanges = false,
                            successMessage = "Settings saved successfully"
                        )
                    }
                    onComplete(true, null)
                } else {
                    _uiState.update { it.copy(isSaving = false, error = error) }
                    onComplete(false, error)
                }
            }
        }
    }

    fun resetToDefault(onComplete: (Boolean, String?) -> Unit) {
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            settingsRepo.resetToDefault { settings, error ->
                if (settings != null) {
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            originalSettings = settings,
                            isSaving = false,
                            hasChanges = false,
                            successMessage = "Settings reset to default"
                        )
                    }
                    onComplete(true, null)
                } else {
                    _uiState.update { it.copy(isSaving = false, error = error) }
                    onComplete(false, error)
                }
            }
        }
    }

    fun discardChanges() {
        _uiState.update {
            it.copy(
                settings = it.originalSettings,
                hasChanges = false
            )
        }
    }

    fun triggerBackup(onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            settingsRepo.triggerBackup { success, error ->
                if (success) {
                    _uiState.update {
                        it.copy(
                            settings = it.settings.copy(lastBackupTime = System.currentTimeMillis()),
                            successMessage = "Backup triggered successfully"
                        )
                    }
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    // Overloaded versions without callbacks for simpler UI usage
    fun saveSettings() = saveSettings { _, _ -> }
    fun resetToDefault() = resetToDefault { _, _ -> }
    fun triggerBackup() = triggerBackup { _, _ -> }

    fun testEmailNotification(email: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            settingsRepo.testEmailNotification(email) { success, error ->
                if (success) {
                    _uiState.update { it.copy(successMessage = "Test email sent to $email") }
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    // Simplified test functions that use the notification email from settings
    fun testEmailNotification() {
        val email = _uiState.value.settings.notificationEmail
        if (email.isNotBlank()) {
            testEmailNotification(email) { _, _ -> }
        }
    }

    fun testSmsNotification(phone: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            settingsRepo.testSmsNotification(phone) { success, error ->
                if (success) {
                    _uiState.update { it.copy(successMessage = "Test SMS sent to $phone") }
                    onComplete(true, null)
                } else {
                    onComplete(false, error)
                }
            }
        }
    }

    fun testSmsNotification() {
        // Stub - would need phone number from somewhere
        _uiState.update { it.copy(successMessage = "Test SMS feature not configured") }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun clearSuccessMessage() = clearSuccess()
}
