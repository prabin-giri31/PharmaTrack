package com.example.pharmatrack.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.pharmatrack.model.NotificationModel
import com.example.pharmatrack.repository.NotificationRepo
import com.example.pharmatrack.repository.NotificationRepoImpl

class NotificationViewModel : ViewModel() {
    private val repository: NotificationRepo = NotificationRepoImpl()
    
    private val _notifications = MutableStateFlow<List<NotificationModel>>(emptyList())
    val notifications: StateFlow<List<NotificationModel>> = _notifications
    
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    
    init {
        fetchNotifications()
        fetchUnreadCount()
    }
    
    fun fetchNotifications() {
        _isLoading.value = true
        repository.getNotifications { notifications, error ->
            _isLoading.value = false
            if (error != null) {
                _error.value = error
            } else {
                _notifications.value = notifications ?: emptyList()
            }
        }
    }
    
    fun fetchUnreadCount() {
        repository.getUnreadCount { count ->
            _unreadCount.value = count
        }
    }
    
    fun markAsRead(notificationId: String) {
        repository.markAsRead(notificationId) { success, error ->
            if (!success) {
                _error.value = error
            }
        }
    }
    
    fun markAllAsRead() {
        repository.markAllAsRead { success, error ->
            if (!success) {
                _error.value = error
            }
        }
    }
    
    fun deleteNotification(notificationId: String) {
        repository.deleteNotification(notificationId) { success, error ->
            if (!success) {
                _error.value = error
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}
