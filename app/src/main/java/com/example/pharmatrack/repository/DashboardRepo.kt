package com.example.pharmatrack.repository

import com.example.pharmatrack.model.DashboardSnapshot
import com.example.pharmatrack.model.DashboardTimeRange

interface DashboardRepo {
    suspend fun fetchSnapshot(timeRange: DashboardTimeRange): DashboardSnapshot
}
