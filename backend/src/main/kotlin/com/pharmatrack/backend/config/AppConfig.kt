package com.pharmatrack.backend.config

import io.github.cdimascio.dotenv.dotenv

data class AppConfig(
    val host: String,
    val port: Int,
    val database: DatabaseSettings,
    val jwt: JwtSettings,
    val email: EmailSettings,
    val app: AppSettings
) {
    companion object {
        fun load(): AppConfig {
            val dotenv = dotenv {
                ignoreIfMissing = true
            }

            return AppConfig(
                host = dotenv["HOST"] ?: "0.0.0.0",
                port = dotenv["PORT"]?.toIntOrNull() ?: 8080,
                database = DatabaseSettings(
                    url = dotenv["DATABASE_URL"] ?: "jdbc:postgresql://localhost:5432/pharmatrack",
                    driver = dotenv["DATABASE_DRIVER"] ?: "org.postgresql.Driver",
                    user = dotenv["DATABASE_USER"] ?: "postgres",
                    password = dotenv["DATABASE_PASSWORD"] ?: "postgres",
                    maxPoolSize = dotenv["DATABASE_MAX_POOL_SIZE"]?.toIntOrNull() ?: 10
                ),
                jwt = JwtSettings(
                    secret = dotenv["JWT_SECRET"] ?: "pharmatrack-super-secret-key-change-in-production",
                    issuer = dotenv["JWT_ISSUER"] ?: "pharmatrack",
                    audience = dotenv["JWT_AUDIENCE"] ?: "pharmatrack-users",
                    realm = dotenv["JWT_REALM"] ?: "pharmatrack",
                    accessTokenExpireMinutes = dotenv["JWT_ACCESS_EXPIRE_MINUTES"]?.toLongOrNull() ?: 15,
                    refreshTokenExpireDays = dotenv["JWT_REFRESH_EXPIRE_DAYS"]?.toLongOrNull() ?: 7
                ),
                email = EmailSettings(
                    host = dotenv["SMTP_HOST"] ?: "smtp.gmail.com",
                    port = dotenv["SMTP_PORT"]?.toIntOrNull() ?: 587,
                    username = dotenv["SMTP_USERNAME"] ?: "",
                    password = dotenv["SMTP_PASSWORD"] ?: "",
                    fromAddress = dotenv["SMTP_FROM_ADDRESS"] ?: "noreply@pharmatrack.com",
                    fromName = dotenv["SMTP_FROM_NAME"] ?: "PharmaTrack"
                ),
                app = AppSettings(
                    name = dotenv["APP_NAME"] ?: "PharmaTrack",
                    baseUrl = dotenv["APP_BASE_URL"] ?: "http://localhost:3000",
                    environment = dotenv["APP_ENV"] ?: "development"
                )
            )
        }
    }
}

data class DatabaseSettings(
    val url: String,
    val driver: String,
    val user: String,
    val password: String,
    val maxPoolSize: Int
)

data class JwtSettings(
    val secret: String,
    val issuer: String,
    val audience: String,
    val realm: String,
    val accessTokenExpireMinutes: Long,
    val refreshTokenExpireDays: Long
)

data class EmailSettings(
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
    val fromAddress: String,
    val fromName: String
)

data class AppSettings(
    val name: String,
    val baseUrl: String,
    val environment: String
) {
    val isProduction: Boolean get() = environment == "production"
    val isDevelopment: Boolean get() = environment == "development"
}
