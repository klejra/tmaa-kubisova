package com.example.divido.feature.groups.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.divido.core.Currency
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.local.GroupMemberEntity
import com.example.divido.feature.groups.data.repository.GroupRepository
import com.example.divido.feature.groups.data.repository.CurrencyChangeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditGroupViewModel(
    private val repository: GroupRepository,
    private val groupId: Long
) : ViewModel() {

    val group: StateFlow<GroupEntity?> = repository.getGroupById(groupId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val members: StateFlow<List<GroupMemberEntity>> = repository.getMembersForGroup(groupId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stav nacitavania / spravy pre prevod meny (ide cez siet).
    private val _isChangingCurrency = MutableStateFlow(false)
    val isChangingCurrency: StateFlow<Boolean> = _isChangingCurrency.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun saveDetails(newName: String, newDescription: String) {
        val current = group.value ?: return
        viewModelScope.launch {
            repository.updateGroupDetails(current, newName, newDescription)
        }
    }

    fun addMember(name: String) {
        viewModelScope.launch { repository.addMember(groupId, name) }
    }

    fun removeMember(member: GroupMemberEntity) {
        viewModelScope.launch { repository.removeMember(member) }
    }

    /** Zmeni menu, sumy sa vzdy prevedu cez API. */
    fun changeCurrency(newCurrency: Currency) {
        val current = group.value ?: return
        viewModelScope.launch {
            _isChangingCurrency.value = true
            when (val result = repository.changeCurrency(current, newCurrency)) {
                is CurrencyChangeResult.Success -> {
                    _message.value = "Currency changed to ${result.to.code}.\n\n" +
                        "Converted at 1 ${result.from.code} = " +
                        "${"%.4f".format(result.rate)} ${result.to.code}" +
                        if (result.date.isNotBlank()) "\n(rate from ${result.date})" else ""
                }
                is CurrencyChangeResult.Error -> {
                    _message.value = "Couldn't change currency: ${result.message}"
                }
            }
            _isChangingCurrency.value = false
        }
    }

    fun dismissMessage() {
        _message.value = null
    }

    class Factory(
        private val repository: GroupRepository,
        private val groupId: Long
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return EditGroupViewModel(repository, groupId) as T
        }
    }
}
