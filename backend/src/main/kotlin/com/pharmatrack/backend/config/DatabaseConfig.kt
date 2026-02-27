package com.pharmatrack.backend.config

import com.pharmatrack.backend.db.tables.*
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory

object DatabaseConfig {
    private val logger = LoggerFactory.getLogger(DatabaseConfig::class.java)
    private lateinit var dataSource: HikariDataSource

    fun init(settings: DatabaseSettings) {
        val config = HikariConfig().apply {
            driverClassName = settings.driver
            jdbcUrl = settings.url
            username = settings.user
            password = settings.password
            maximumPoolSize = settings.maxPoolSize
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
            validate()
        }

        dataSource = HikariDataSource(config)
        Database.connect(dataSource)

        // Create tables
        transaction {
            SchemaUtils.create(
                UsersTable,
                RolesTable,
                UserRolesTable,
                RefreshTokensTable,
                OtpTokensTable,
                PasswordResetTokensTable,
                ActivityLogsTable
            )
            logger.info("Database schema created/updated")
        }

        // Seed default roles and super admin
        seedDefaultData()
    }

    private fun seedDefaultData() {
        transaction {
            // Create default roles if not exist
            val roles = listOf("USER", "SUPPLIER", "MANAGER", "ADMIN", "SUPER_ADMIN")
            roles.forEach { roleName ->
                val existingRole = RoleEntity.find { RolesTable.name eq roleName }.firstOrNull()
                if (existingRole == null) {
                    RoleEntity.new {
                        name = roleName
                        description = "${roleName.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }} role"
                        level = roles.indexOf(roleName) + 1
                    }
                    logger.info("Created role: $roleName")
                }
            }

            // Create default super admin if not exists
            val adminEmail = "admin@pharmatrack.com"
            val existingAdmin = UserEntity.find { UsersTable.email eq adminEmail }.firstOrNull()
            if (existingAdmin == null) {
                val adminUser = UserEntity.new {
                    email = adminEmail
                    passwordHash = org.mindrot.jbcrypt.BCrypt.hashpw("Admin@123", org.mindrot.jbcrypt.BCrypt.gensalt())
                    fullName = "System Administrator"
                    status = com.pharmatrack.shared.models.UserStatus.ACTIVE.name
                    emailVerified = true
                }
                val superAdminRole = RoleEntity.find { RolesTable.name eq "SUPER_ADMIN" }.first()
                UserRoleEntity.new {
                    user = adminUser
                    role = superAdminRole
                }
                logger.info("Created default super admin: $adminEmail")
            }
        }
    }

    fun close() {
        if (::dataSource.isInitialized) {
            dataSource.close()
        }
    }
}
