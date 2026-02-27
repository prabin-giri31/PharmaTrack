package com.pharmatrack.backend.db.tables

import org.jetbrains.exposed.dao.LongEntity
import org.jetbrains.exposed.dao.LongEntityClass
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime
import java.time.LocalDateTime

// ==================== Users Table ====================

object UsersTable : LongIdTable("users") {
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val fullName = varchar("full_name", 100)
    val phone = varchar("phone", 20).nullable()
    val avatarUrl = varchar("avatar_url", 500).nullable()
    val status = varchar("status", 50).default("PENDING_VERIFICATION")
    val emailVerified = bool("email_verified").default(false)
    val lastLoginAt = datetime("last_login_at").nullable()
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

class UserEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<UserEntity>(UsersTable)

    var email by UsersTable.email
    var passwordHash by UsersTable.passwordHash
    var fullName by UsersTable.fullName
    var phone by UsersTable.phone
    var avatarUrl by UsersTable.avatarUrl
    var status by UsersTable.status
    var emailVerified by UsersTable.emailVerified
    var lastLoginAt by UsersTable.lastLoginAt
    var createdAt by UsersTable.createdAt
    var updatedAt by UsersTable.updatedAt

    val roles by UserRoleEntity referrersOn UserRolesTable.user
}

// ==================== Roles Table ====================

object RolesTable : LongIdTable("roles") {
    val name = varchar("name", 50).uniqueIndex()
    val description = varchar("description", 255).nullable()
    val level = integer("level").default(1)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}

class RoleEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<RoleEntity>(RolesTable)

    var name by RolesTable.name
    var description by RolesTable.description
    var level by RolesTable.level
    var createdAt by RolesTable.createdAt
}

// ==================== User Roles Junction Table ====================

object UserRolesTable : LongIdTable("user_roles") {
    val user = reference("user_id", UsersTable)
    val role = reference("role_id", RolesTable)
    val assignedAt = datetime("assigned_at").default(LocalDateTime.now())

    init {
        uniqueIndex(user, role)
    }
}

class UserRoleEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<UserRoleEntity>(UserRolesTable)

    var user by UserEntity referencedOn UserRolesTable.user
    var role by RoleEntity referencedOn UserRolesTable.role
    var assignedAt by UserRolesTable.assignedAt
}

// ==================== Refresh Tokens Table ====================

object RefreshTokensTable : LongIdTable("refresh_tokens") {
    val user = reference("user_id", UsersTable)
    val token = varchar("token", 500).uniqueIndex()
    val deviceInfo = varchar("device_info", 255).nullable()
    val ipAddress = varchar("ip_address", 50).nullable()
    val expiresAt = datetime("expires_at")
    val isRevoked = bool("is_revoked").default(false)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}

class RefreshTokenEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<RefreshTokenEntity>(RefreshTokensTable)

    var user by UserEntity referencedOn RefreshTokensTable.user
    var token by RefreshTokensTable.token
    var deviceInfo by RefreshTokensTable.deviceInfo
    var ipAddress by RefreshTokensTable.ipAddress
    var expiresAt by RefreshTokensTable.expiresAt
    var isRevoked by RefreshTokensTable.isRevoked
    var createdAt by RefreshTokensTable.createdAt
}

// ==================== OTP Tokens Table ====================

object OtpTokensTable : LongIdTable("otp_tokens") {
    val user = reference("user_id", UsersTable)
    val code = varchar("code", 10)
    val type = varchar("type", 50) // EMAIL_VERIFICATION, LOGIN, PASSWORD_RESET
    val expiresAt = datetime("expires_at")
    val isUsed = bool("is_used").default(false)
    val attempts = integer("attempts").default(0)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}

class OtpTokenEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<OtpTokenEntity>(OtpTokensTable)

    var user by UserEntity referencedOn OtpTokensTable.user
    var code by OtpTokensTable.code
    var type by OtpTokensTable.type
    var expiresAt by OtpTokensTable.expiresAt
    var isUsed by OtpTokensTable.isUsed
    var attempts by OtpTokensTable.attempts
    var createdAt by OtpTokensTable.createdAt
}

// ==================== Password Reset Tokens Table ====================

object PasswordResetTokensTable : LongIdTable("password_reset_tokens") {
    val user = reference("user_id", UsersTable)
    val token = varchar("token", 500).uniqueIndex()
    val expiresAt = datetime("expires_at")
    val isUsed = bool("is_used").default(false)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}

class PasswordResetTokenEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<PasswordResetTokenEntity>(PasswordResetTokensTable)

    var user by UserEntity referencedOn PasswordResetTokensTable.user
    var token by PasswordResetTokensTable.token
    var expiresAt by PasswordResetTokensTable.expiresAt
    var isUsed by PasswordResetTokensTable.isUsed
    var createdAt by PasswordResetTokensTable.createdAt
}

// ==================== Activity Logs Table ====================

object ActivityLogsTable : LongIdTable("activity_logs") {
    val user = reference("user_id", UsersTable).nullable()
    val action = varchar("action", 100)
    val entityType = varchar("entity_type", 50).nullable()
    val entityId = varchar("entity_id", 50).nullable()
    val description = text("description").nullable()
    val ipAddress = varchar("ip_address", 50).nullable()
    val userAgent = varchar("user_agent", 500).nullable()
    val metadata = text("metadata").nullable() // JSON
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}

class ActivityLogEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<ActivityLogEntity>(ActivityLogsTable)

    var user by UserEntity optionalReferencedOn ActivityLogsTable.user
    var action by ActivityLogsTable.action
    var entityType by ActivityLogsTable.entityType
    var entityId by ActivityLogsTable.entityId
    var description by ActivityLogsTable.description
    var ipAddress by ActivityLogsTable.ipAddress
    var userAgent by ActivityLogsTable.userAgent
    var metadata by ActivityLogsTable.metadata
    var createdAt by ActivityLogsTable.createdAt
}
