package com.example.divido.feature.groups.data.repository

import com.example.divido.core.Currency
import com.example.divido.core.network.ConversionResult
import com.example.divido.core.network.CurrencyRepository
import com.example.divido.feature.expenses.data.local.ExpenseDao
import com.example.divido.feature.groups.data.local.GroupDao
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.local.GroupMemberEntity
import kotlinx.coroutines.flow.Flow

class GroupRepository(
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao? = null,
    private val currencyRepository: CurrencyRepository = CurrencyRepository()
) {

    fun getAllGroups(): Flow<List<GroupEntity>> {
        return groupDao.getAllGroups()
    }

    fun getGroupById(groupId: Long): Flow<GroupEntity?> {
        return groupDao.getGroupById(groupId)
    }

    fun getMembersForGroup(groupId: Long): Flow<List<GroupMemberEntity>> {
        return groupDao.getMembersForGroup(groupId)
    }

    suspend fun createGroup(name: String, description: String, currency: String, memberNames: List<String>) {
        val groupId = groupDao.insertGroup(
            GroupEntity(name = name, description = description, currency = currency)
        )
        memberNames.forEach { memberName ->
            if (memberName.isNotBlank()) {
                groupDao.insertMember(
                    GroupMemberEntity(groupId = groupId, name = memberName.trim())
                )
            }
        }
    }

    suspend fun deleteGroup(group: GroupEntity) {
        groupDao.deleteGroup(group)
    }

    // --- Upravy ---

    /** Premenuje skupinu/zmeni jej popis */
    suspend fun updateGroupDetails(group: GroupEntity, newName: String, newDescription: String) {
        groupDao.updateGroup(
            group.copy(name = newName.trim(), description = newDescription.trim())
        )
    }

    /** Prida noveho clena do skupiny, zacina na nule (existujuce vydavky sa nemenia). */
    suspend fun addMember(groupId: Long, name: String) {
        if (name.isNotBlank()) {
            groupDao.insertMember(GroupMemberEntity(groupId = groupId, name = name.trim()))
        }
    }

    /** Odstrani clena: zmaze kazdy vydavok, ktory zaplatil a zmaze jeho podiely v ostatnych
     * vydavkoch. Zostatky sa prepocitaju.
     */
    suspend fun removeMember(member: GroupMemberEntity) {
        expenseDao?.deleteExpensesPaidByMember(member.groupId, member.id)
        expenseDao?.deleteSharesForMember(member.id)
        groupDao.deleteMember(member)
    }

    /** Zmeni menu v skupine podla aktualneho kurzu. Vrati [CurrencyChangeResult]
     * s uspechom a kurzom alebo s chybou.
     */
    suspend fun changeCurrency(
        group: GroupEntity,
        newCurrency: Currency
    ): CurrencyChangeResult {
        val current = Currency.fromCode(group.currency)
        if (current == newCurrency) {
            return CurrencyChangeResult.Error("That is already the group's currency.")
        }

        if (expenseDao != null) {
            when (val result = currencyRepository.convertOne(current, newCurrency)) {
                is ConversionResult.Success -> {
                    expenseDao.scaleExpenseAmounts(group.id, result.rate)
                    expenseDao.scaleExpenseShares(group.id, result.rate)
                    groupDao.updateGroup(group.copy(currency = newCurrency.code))
                    return CurrencyChangeResult.Success(
                        from = current,
                        to = newCurrency,
                        rate = result.rate,
                        date = result.date
                    )
                }
                is ConversionResult.Error -> return CurrencyChangeResult.Error(result.message)
            }
        }
        // Fallback (no expense access): just relabel.
        groupDao.updateGroup(group.copy(currency = newCurrency.code))
        return CurrencyChangeResult.Success(current, newCurrency, 1.0, "")
    }
}

/** Vysledok zmeny meny, obsahuje kurz, aby ho UI mohlo zobrazit. */
sealed interface CurrencyChangeResult {
    data class Success(
        val from: Currency,
        val to: Currency,
        val rate: Double,
        val date: String
    ) : CurrencyChangeResult

    data class Error(val message: String) : CurrencyChangeResult
}
