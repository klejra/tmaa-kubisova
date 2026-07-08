package com.example.divido.feature.expenses.data.repository

import com.example.divido.feature.expenses.data.local.ExpenseDao
import com.example.divido.feature.expenses.data.local.ExpenseEntity
import com.example.divido.feature.expenses.data.local.ExpenseMemberEntity
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    fun getExpensesForGroup(groupId: Long): Flow<List<ExpenseEntity>> {
        return expenseDao.getExpensesForGroup(groupId)
    }

    fun getMembersForExpense(expenseId: Long): Flow<List<ExpenseMemberEntity>> {
        return expenseDao.getMembersForExpense(expenseId)
    }

    fun getAllExpenseMembersForGroup(groupId: Long): Flow<List<ExpenseMemberEntity>> {
        return expenseDao.getAllExpenseMembersForGroup(groupId)
    }

    suspend fun createExpense(
        groupId: Long,
        description: String,
        totalAmount: Double,
        paidByMemberId: Long,
        splitType: String,
        memberSplits: Map<Long, Pair<String, Double>>
    ) {
        val expenseId = expenseDao.insertExpense(
            ExpenseEntity(
                groupId = groupId,
                description = description,
                totalAmount = totalAmount,
                paidByMemberId = paidByMemberId,
                splitType = splitType
            )
        )
        memberSplits.forEach { (memberId, nameAndAmount) ->
            expenseDao.insertExpenseMember(
                ExpenseMemberEntity(
                    expenseId = expenseId,
                    memberId = memberId,
                    memberName = nameAndAmount.first,
                    amountOwed = nameAndAmount.second
                )
            )
        }
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.deleteExpense(expense)
    }

    suspend fun getExpenseByIdOnce(expenseId: Long): ExpenseEntity? {
        return expenseDao.getExpenseByIdOnce(expenseId)
    }

    suspend fun getMembersForExpenseOnce(expenseId: Long): List<ExpenseMemberEntity> {
        return expenseDao.getMembersForExpenseOnce(expenseId)
    }

    /** Aktualizuje existujuci vydavok a uplne nahradi jeho riadky podielov. */
    suspend fun updateExpense(
        expenseId: Long,
        description: String,
        totalAmount: Double,
        paidByMemberId: Long,
        splitType: String,
        memberSplits: Map<Long, Pair<String, Double>>
    ) {
        val existing = expenseDao.getExpenseByIdOnce(expenseId) ?: return
        expenseDao.updateExpense(
            existing.copy(
                description = description,
                totalAmount = totalAmount,
                paidByMemberId = paidByMemberId,
                splitType = splitType
            )
        )
        expenseDao.deleteMembersForExpense(expenseId)
        memberSplits.forEach { (memberId, nameAndAmount) ->
            expenseDao.insertExpenseMember(
                ExpenseMemberEntity(
                    expenseId = expenseId,
                    memberId = memberId,
                    memberName = nameAndAmount.first,
                    amountOwed = nameAndAmount.second
                )
            )
        }
    }
}