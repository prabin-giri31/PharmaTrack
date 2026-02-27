package com.pharmatrack.backend.dashboard

import com.pharmatrack.shared.dto.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.dashboardRoutes(dashboardService: DashboardService) {

    route("/api/dashboard") {

        authenticate("auth-jwt") {

            // Get dashboard KPIs
            get("/kpis") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                // Parse filter from query params
                val periodParam = call.request.queryParameters["period"] ?: "TODAY"
                val filter = DashboardFilter(
                    period = try {
                        DashboardPeriod.valueOf(periodParam.uppercase())
                    } catch (e: Exception) {
                        DashboardPeriod.TODAY
                    },
                    startDate = call.request.queryParameters["startDate"],
                    endDate = call.request.queryParameters["endDate"],
                    branchId = call.request.queryParameters["branchId"]
                )

                val kpis = dashboardService.getKpis(filter, userId)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = kpis))
            }

            // Get quick actions based on user role
            get("/quick-actions") {
                val principal = call.principal<JWTPrincipal>()!!
                val userRole = principal.payload.getClaim("role").asString()

                val actions = dashboardService.getQuickActions(userRole)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = actions))
            }

            // Get dashboard configuration
            get("/config") {
                val principal = call.principal<JWTPrincipal>()!!
                val userRole = principal.payload.getClaim("role").asString()

                val config = dashboardService.getDashboardConfig(userRole)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = config))
            }

            // Get recent activities
            get("/activities") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                val filter = DashboardFilter(period = DashboardPeriod.TODAY)
                val kpis = dashboardService.getKpis(filter, userId)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = kpis.recentActivity))
            }

            // Get sales trend
            get("/sales-trend") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                val periodParam = call.request.queryParameters["period"] ?: "LAST_7_DAYS"
                val filter = DashboardFilter(
                    period = try {
                        DashboardPeriod.valueOf(periodParam.uppercase())
                    } catch (e: Exception) {
                        DashboardPeriod.LAST_7_DAYS
                    }
                )

                val kpis = dashboardService.getKpis(filter, userId)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = kpis.salesTrend))
            }

            // Get stock alerts
            get("/stock-alerts") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                val filter = DashboardFilter(period = DashboardPeriod.TODAY)
                val kpis = dashboardService.getKpis(filter, userId)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = kpis.stockAlerts))
            }

            // Get top selling items
            get("/top-selling") {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = principal.payload.getClaim("userId").asLong()

                val filter = DashboardFilter(period = DashboardPeriod.LAST_30_DAYS)
                val kpis = dashboardService.getKpis(filter, userId)
                call.respond(HttpStatusCode.OK, ApiResponse(success = true, data = kpis.topSellingItems))
            }
        }
    }
}
