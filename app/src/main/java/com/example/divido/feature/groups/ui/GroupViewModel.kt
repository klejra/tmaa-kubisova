package com.example.divido.feature.groups.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.divido.core.cloud.CloudSyncRepository
import com.example.divido.core.cloud.RestoreResult
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.repository.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GroupViewModel(
    private val repository: GroupRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    val groups: StateFlow<List<GroupEntity>> = repository.getAllGroups()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createGroup(name: String, description: String, currency: String, memberNames: List<String>) {
        viewModelScope.launch {
            repository.createGroup(name, description, currency, memberNames)
        }
    }

    fun deleteGroup(group: GroupEntity) {
        viewModelScope.launch {
            repository.deleteGroup(group)
        }
    }

    // --- Obnovi skupinu z cloudu (Firestore) podla zdielacieho kodu ---

    private val _restoreResult = MutableStateFlow<RestoreResult?>(null)
    val restoreResult: StateFlow<RestoreResult?> = _restoreResult.asStateFlow()

    private val _isRestoring = MutableStateFlow(false)
    val isRestoring: StateFlow<Boolean> = _isRestoring.asStateFlow()

    fun restoreFromCloud(shareCode: String) {
        viewModelScope.launch {
            _isRestoring.value = true
            _restoreResult.value = cloudSyncRepository.restoreGroup(shareCode)
            _isRestoring.value = false
        }
    }

    fun dismissRestoreResult() {
        _restoreResult.value = null
    }

    class Factory(
        private val repository: GroupRepository,
        private val cloudSyncRepository: CloudSyncRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return GroupViewModel(repository, cloudSyncRepository) as T
        }
    }
}
