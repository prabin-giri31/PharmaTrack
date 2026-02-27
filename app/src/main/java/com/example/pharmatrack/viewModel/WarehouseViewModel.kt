package com.example.pharmatrack.viewModel

import androidx.lifecycle.ViewModel
import com.example.pharmatrack.model.WarehouseModel
import com.example.pharmatrack.repository.WarehouseRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class WarehouseViewModel(private val repository: WarehouseRepo) : ViewModel() {
    private val _warehouses = MutableStateFlow<List<WarehouseModel>>(emptyList())
    val warehouses: StateFlow<List<WarehouseModel>> = _warehouses

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    init {
        fetchWarehouses()
    }

    private fun fetchWarehouses() {
        _loading.value = true
        repository.getWarehouses { list, _ ->
            _warehouses.value = list ?: emptyList()
            _loading.value = false
        }
    }

    fun addWarehouse(warehouse: WarehouseModel, callback: (Boolean, String?) -> Unit) {
        repository.addWarehouse(warehouse, callback)
    }
}
