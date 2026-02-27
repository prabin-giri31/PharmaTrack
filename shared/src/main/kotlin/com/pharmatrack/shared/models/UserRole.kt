package com.pharmatrack.shared.models

import kotlinx.serialization.Serializable

@Serializable
enum class UserRole(val level: Int) {
    USER(1),
    SUPPLIER(2),
    MANAGER(3),
    ADMIN(4),
    SUPER_ADMIN(5);

    companion object {
        fun fromString(value: String): UserRole = entries.find { 
            it.name.equals(value, ignoreCase = true) 
        } ?: USER

        fun hasPermission(role: UserRole, requiredLevel: Int): Boolean = role.level >= requiredLevel
    }
}

@Serializable
enum class UserStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    PENDING_VERIFICATION
}
