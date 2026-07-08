package com.example.divido.feature.expenses.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY createdAt DESC")
    fun getExpensesForGroup(groupId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expense_members WHERE expenseId = :expenseId")
    fun getMembersForExpense(expenseId: Long): Flow<List<ExpenseMemberEntity>>

    @Query(
        "SELECT em.* FROM expense_members em " +
            "INNER JOIN expenses e ON em.expenseId = e.id " +
            "WHERE e.groupId = :groupId"
    )
    fun getAllExpenseMembersForGroup(groupId: Long): Flow<List<ExpenseMemberEntity>>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert
    suspend fun insertExpenseMember(expenseMember: ExpenseMemberEntity): Long

    @Query("SELECT * FROM expenses WHERE groupId = :groupId")
    suspend fun getExpensesForGroupOnce(groupId: Long): List<ExpenseEntity>

    @Query(
        "SELECT em.* FROM expense_members em " +
            "INNER JOIN expenses e ON em.expenseId = e.id " +
            "WHERE e.groupId = :groupId"
    )
    suspend fun getAllExpenseMembersForGroupOnce(groupId: Long): List<ExpenseMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenseMember(expenseMember: ExpenseMemberEntity)

    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseByIdOnce(expenseId: Long): ExpenseEntity?

    @Query("SELECT * FROM expense_members WHERE expenseId = :expenseId")
    suspend fun getMembersForExpenseOnce(expenseId: Long): List<ExpenseMemberEntity>

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expense_members WHERE expenseId = :expenseId")
    suspend fun deleteMembersForExpense(expenseId: Long)

    @Query("DELETE FROM expenses WHERE groupId = :groupId AND paidByMemberId = :memberId")
    suspend fun deleteExpensesPaidByMember(groupId: Long, memberId: Long)

    @Query("DELETE FROM expense_members WHERE memberId = :memberId")
    suspend fun deleteSharesForMember(memberId: Long)

    @Query("UPDATE expenses SET totalAmount = totalAmount * :factor WHERE groupId = :groupId")
    suspend fun scaleExpenseAmounts(groupId: Long, factor: Double)

    @Query("UPDATE expense_members SET amountOwed = amountOwed * :factor WHERE expenseId IN (SELECT id FROM expenses WHERE groupId = :groupId)")
    suspend fun scaleExpenseShares(groupId: Long, factor: Double)
}