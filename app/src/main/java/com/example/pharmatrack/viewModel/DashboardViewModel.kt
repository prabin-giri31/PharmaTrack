package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pharmatrack.model.DashboardSnapshot
import com.example.pharmatrack.model.DashboardTimeRange
import com.example.pharmatrack.repository.DashboardRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: DashboardRepo) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState

    init {
        fetch(DashboardTimeRange.TODAY)
    }

    fun setTimeRange(range: DashboardTimeRange) {
        if (_uiState.value.timeRange != range) {
            fetch(range)
        }
    }

    fun refresh() = fetch(_uiState.value.timeRange)

    private fun fetch(range: DashboardTimeRange) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val snapshot: DashboardSnapshot = repository.fetchSnapshot(range)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        timeRange = range,
                        snapshot = snapshot,
                        error = null
                    )
                }
            } catch (throwable: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message ?: "Unable to load dashboard"
                    )
                }
            }
        }
    }
}


data class DashboardUiState(
    val isLoading: Boolean = false,
    val timeRange: DashboardTimeRange = DashboardTimeRange.TODAY,
    val snapshot: DashboardSnapshot = DashboardSnapshot.EMPTY,
    val error: String? = null
)
