package com.pharmatrack.backend.plugins

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.pharmatrack.backend.config.JwtSettings
import com.pharmatrack.shared.dto.ApiError
import com.pharmatrack.shared.dto.ApiResponse
import com.pharmatrack.shared.dto.ErrorCodes
import com.pharmatrack.shared.models.UserRole
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import io.ktor.server.routing.*


fun Application.configureSecurity(jwtSettings: JwtSettings) {
    install(Authentication) {
        jwt("auth-jwt") {
            realm = jwtSettings.realm

            verifier(
                JWT.require(Algorithm.HMAC256(jwtSettings.secret))
                    .withIssuer(jwtSettings.issuer)
                    .withAudience(jwtSettings.audience)
                    .build()
            )

            validate { credential ->
                val userId = credential.payload.getClaim("userId").asLong()
                val email = credential.payload.getClaim("email").asString()
                val role = credential.payload.getClaim("role").asString()
                val type = credential.payload.getClaim("type").asString()

                // Only accept access tokens, not refresh tokens
                if (type != "access") {
                    return@validate null
                }

                if (userId != null && email != null && role != null) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }

            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiResponse<Unit>(
                        success = false,
                        error = ApiError(
                            code = ErrorCodes.UNAUTHORIZED,
                            message = "Invalid or expired token"
                        )
                    )
                )
            }
        }
    }
}

// Role-based authorization helper
class RoleAuthorization(config: Configuration) {
    private val requiredRoles = config.roles

    class Configuration {
        var roles: Set<UserRole> = emptySet()
    }

    companion object Plugin : BaseRouteScopedPlugin<Configuration, RoleAuthorization> {
        override val key = AttributeKey<RoleAuthorization>("RoleAuthorization")

        override fun install(pipeline: ApplicationCallPipeline, configure: Configuration.() -> Unit): RoleAuthorization {
            val config = Configuration().apply(configure)
            val plugin = RoleAuthorization(config)

            pipeline.intercept(ApplicationCallPipeline.Plugins) {
                val principal = call.principal<JWTPrincipal>()
                if (principal == null) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ApiResponse<Unit>(
                            success = false,
                            error = ApiError(code = ErrorCodes.UNAUTHORIZED, message = "Authentication required")
                        )
                    )
                    finish()
                    return@intercept
                }

                val userRole = principal.payload.getClaim("role").asString()?.let {
                    try { UserRole.valueOf(it) } catch (e: Exception) { null }
                }

                if (userRole == null || !plugin.requiredRoles.any { UserRole.hasPermission(userRole, it.level) }) {
                    call.respond(
                        HttpStatusCode.Forbidden,
                        ApiResponse<Unit>(
                            success = false,
                            error = ApiError(code = ErrorCodes.FORBIDDEN, message = "Insufficient permissions")
                        )
                    )
                    finish()
                    return@intercept
                }
            }

            return plugin
        }
    }
}

// Extension function to require roles on a route
fun Route.requireRole(vararg roles: UserRole, build: Route.() -> Unit): Route {
    val route = createChild(object : RouteSelector() {
        override fun evaluate(context: RoutingResolveContext, segmentIndex: Int) = RouteSelectorEvaluation.Constant
    })
    route.install(RoleAuthorization) {
        this.roles = roles.toSet()
    }
    route.build()
    return route
}
