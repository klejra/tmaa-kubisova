package com.example.divido.feature.expenses.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.divido.feature.expenses.data.local.ExpenseEntity
import com.example.divido.feature.expenses.data.local.ExpenseMemberEntity
import com.example.divido.feature.expenses.data.repository.ExpenseRepository
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.local.GroupMemberEntity
import com.example.divido.feature.groups.data.repository.GroupRepository
import com.example.divido.core.cloud.CloudSyncRepository
import com.example.divido.core.cloud.UploadResult
import com.example.divido.core.network.ConversionResult
import com.example.divido.core.network.CurrencyRepository
import com.example.divido.core.Currency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Jedna navrhovana platba pri vyrovnavani dlhov: [fromId] zaplati osobe [toId] sumu [amount].*/
data class Transfer(
    val fromId: Long,
    val toId: Long,
    val amount: Double
)

/** Stav jedneho clena v cistom:
 * net > 0  -> maju dostat peniaze (zaplatili viac ako dlzia)
 * net < 0  -> dlzia peniaze (spotrebovali viac ako zaplatili)
 */
data class MemberBalance(
    val memberId: Long,
    val memberName: String,
    val net: Double
)

class ExpenseViewModel(
    private val expenseRepository: ExpenseRepository,
    private val groupRepository: GroupRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val currencyRepository: CurrencyRepository,
    private val groupId: Long
) : ViewModel() {

    val expenses: StateFlow<List<ExpenseEntity>> = expenseRepository
        .getExpensesForGroup(groupId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val group: StateFlow<GroupEntity?> = groupRepository
        .getGroupById(groupId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val members: StateFlow<List<GroupMemberEntity>> = groupRepository
        .getMembersForGroup(groupId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Kazdy riadok clena vydavku v danej skupine, pouzivany pre zostatky a podrobny vypis.*/
    val allExpenseMembers: StateFlow<List<ExpenseMemberEntity>> = expenseRepository
        .getAllExpenseMembersForGroup(groupId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createExpense(
        description: String,
        totalAmount: Double,
        paidByMemberId: Long,
        splitType: String,
        memberSplits: Map<Long, Pair<String, Double>>
    ) {
        viewModelScope.launch {
            expenseRepository.createExpense(
                groupId = groupId,
                description = description,
                totalAmount = totalAmount,
                paidByMemberId = paidByMemberId,
                splitType = splitType,
                memberSplits = memberSplits
            )
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense)
        }
    }

    fun updateExpense(
        expenseId: Long,
        description: String,
        totalAmount: Double,
        paidByMemberId: Long,
        splitType: String,
        memberSplits: Map<Long, Pair<String, Double>>
    ) {
        viewModelScope.launch {
            expenseRepository.updateExpense(
                expenseId = expenseId,
                description = description,
                totalAmount = totalAmount,
                paidByMemberId = paidByMemberId,
                splitType = splitType,
                memberSplits = memberSplits
            )
        }
    }

    suspend fun loadExpenseForEdit(expenseId: Long): Pair<ExpenseEntity, List<ExpenseMemberEntity>>? {
        val expense = expenseRepository.getExpenseByIdOnce(expenseId) ?: return null
        val shares = expenseRepository.getMembersForExpenseOnce(expenseId)
        return expense to shares
    }

    fun getMembersForExpense(expenseId: Long): Flow<List<ExpenseMemberEntity>> {
        return expenseRepository.getMembersForExpense(expenseId)
    }

    // --- Prevod meny (Retrofit API) ---

    private val _conversion = MutableStateFlow<ConversionResult?>(null)
    val conversion: StateFlow<ConversionResult?> = _conversion.asStateFlow()

    private val _isConverting = MutableStateFlow(false)
    val isConverting: StateFlow<Boolean> = _isConverting.asStateFlow()

    /** Prevedie cely sucet vydavkov v skupine do druhej meny. */
    fun convertTotal() {
        viewModelScope.launch {
            _isConverting.value = true
            val total = expenses.value.sumOf { it.totalAmount }
            val from = Currency.fromCode(group.value?.currency)
            _conversion.value = currencyRepository.convert(total, from)
            _isConverting.value = false
        }
    }

    fun dismissConversion() {
        _conversion.value = null
    }

    // --- Zaloha do cloudu (Firestore) ---

    private val _uploadResult = MutableStateFlow<UploadResult?>(null)
    val uploadResult: StateFlow<UploadResult?> = _uploadResult.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    /** Zalohuje tuto skupinu a vydavky do FIrestore a vrati kod na zdielanie. */
    fun backUpToCloud() {
        viewModelScope.launch {
            _isUploading.value = true
            _uploadResult.value = cloudSyncRepository.uploadGroup(groupId)
            _isUploading.value = false
        }
    }

    fun dismissUploadResult() {
        _uploadResult.value = null
    }

    companion object {
        /** Vypocita stav v cistom kazdeho clena z vydavkov a riadkov podielov,
         * net = vsetko co osoba zaplatila - jej podiel na kazdom vydavku
         */
        fun computeBalances(
            members: List<GroupMemberEntity>,
            expenses: List<ExpenseEntity>,
            expenseMembers: List<ExpenseMemberEntity>
        ): List<MemberBalance> {
            val net = HashMap<Long, Double>()
            members.forEach { net[it.id] = 0.0 }

            // Peniaze ktore kazdy clen zaplatil (bol platcom).
            expenses.forEach { expense ->
                net[expense.paidByMemberId] =
                    (net[expense.paidByMemberId] ?: 0.0) + expense.totalAmount
            }

            // Peniaze ktore kazdy clen spotreboval (jeho posiel na vydavkoch).
            expenseMembers.forEach { share ->
                net[share.memberId] =
                    (net[share.memberId] ?: 0.0) - share.amountOwed
            }

            return members.map { member ->
                MemberBalance(
                    memberId = member.id,
                    memberName = member.name,
                    net = round2(net[member.id] ?: 0.0)
                )
            }
        }

        /** Greedy vyrovnanie: opakovane sparuje najvacsieho dlznika s najvacsim veritelom,
         * tym vznikne najmensi mozny pocet platieb.
         */
        fun computeTransfers(balances: List<MemberBalance>): List<Transfer> {
            val debtors = balances.filter { it.net < -0.005 }
                .map { it.memberId to -it.net }.toMutableList()   // kladna suma ktoru dlhuju
            val creditors = balances.filter { it.net > 0.005 }
                .map { it.memberId to it.net }.toMutableList()     // kladna suma ktoru maju dostat

            val transfers = mutableListOf<Transfer>()

            while (debtors.isNotEmpty() && creditors.isNotEmpty()) {
                val biggestDebtor = debtors.maxByOrNull { it.second }!!
                val biggestCreditor = creditors.maxByOrNull { it.second }!!
                val debtorId = biggestDebtor.first
                val creditorId = biggestCreditor.first

                val pay = minOf(biggestDebtor.second, biggestCreditor.second)
                if (pay > 0.005) {
                    transfers.add(Transfer(debtorId, creditorId, round2(pay)))
                }

                val newDebt = biggestDebtor.second - pay
                val newCredit = biggestCreditor.second - pay

                debtors.removeAll { it.first == debtorId }
                creditors.removeAll { it.first == creditorId }
                if (newDebt > 0.005) debtors.add(debtorId to newDebt)
                if (newCredit > 0.005) creditors.add(creditorId to newCredit)
            }
            return transfers
        }

        private fun round2(value: Double): Double =
            Math.round(value * 100.0) / 100.0
    }

    class Factory(
        private val expenseRepository: ExpenseRepository,
        private val groupRepository: GroupRepository,
        private val cloudSyncRepository: CloudSyncRepository,
        private val currencyRepository: CurrencyRepository,
        private val groupId: Long
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(
                expenseRepository,
                groupRepository,
                cloudSyncRepository,
                currencyRepository,
                groupId
            ) as T
        }
    }
}
