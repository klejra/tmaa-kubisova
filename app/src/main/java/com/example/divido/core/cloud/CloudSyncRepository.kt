package com.example.divido.core.cloud

import com.example.divido.feature.expenses.data.local.ExpenseDao
import com.example.divido.feature.expenses.data.local.ExpenseEntity
import com.example.divido.feature.expenses.data.local.ExpenseMemberEntity
import com.example.divido.feature.groups.data.local.GroupDao
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.local.GroupMemberEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Upload da uzivatelovi kod, vdaka ktoremu moze uzivatel obnovit skupinu na
 * zaklade id skupiny. */
sealed interface UploadResult {
    data class Success(val shareCode: String) : UploadResult
    data class Error(val message: String) : UploadResult
}

sealed interface RestoreResult {
    data class Success(val groupName: String) : RestoreResult
    data class Error(val message: String) : RestoreResult
}

/** Pouzivam Cloud Firestore.
 * Layout vo Firestore:
 * groups/<shareCode> -> { udaje skupiny, members[], expenses[], expenseMembers[] }
 * Cela skupina sa uklada do jedneho dokumentu ako vnorene zoznamy, vdaka comu
 * citanie a zapis prebehnu v jednom kroku.
 */
class CloudSyncRepository(
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao
) {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    /** Uploadne skupinu so vsetkymi udajmi. Vrati kod ktory mozu pouzit ini uzivatelia. */
    suspend fun uploadGroup(groupId: Long): UploadResult {
        return try {
            val group = groupDao.getGroupByIdOnce(groupId)
                ?: return UploadResult.Error("Group not found.")
            val members = groupDao.getMembersForGroupOnce(groupId)
            val expenses = expenseDao.getExpensesForGroupOnce(groupId)
            val expenseMembers = expenseDao.getAllExpenseMembersForGroupOnce(groupId)

            val shareCode = generateShareCode()

            val payload = hashMapOf(
                "name" to group.name,
                "description" to group.description,
                "currency" to group.currency,
                "createdAt" to group.createdAt,
                "members" to members.map {
                    mapOf("id" to it.id, "name" to it.name)
                },
                "expenses" to expenses.map {
                    mapOf(
                        "id" to it.id,
                        "description" to it.description,
                        "totalAmount" to it.totalAmount,
                        "paidByMemberId" to it.paidByMemberId,
                        "splitType" to it.splitType,
                        "createdAt" to it.createdAt
                    )
                },
                "expenseMembers" to expenseMembers.map {
                    mapOf(
                        "id" to it.id,
                        "expenseId" to it.expenseId,
                        "memberId" to it.memberId,
                        "memberName" to it.memberName,
                        "amountOwed" to it.amountOwed
                    )
                }
            )

            firestore.collection("groups")
                .document(shareCode)
                .set(payload)
                .await()

            UploadResult.Success(shareCode)
        } catch (e: Exception) {
            UploadResult.Error(e.localizedMessage ?: "Upload failed.")
        }
    }

    /** Stiahne skupinu podla kodu a zapise ju do lokalnej databazy */
    @Suppress("UNCHECKED_CAST")
    suspend fun restoreGroup(shareCode: String): RestoreResult {
        return try {
            val snapshot = firestore.collection("groups")
                .document(shareCode.trim().uppercase())
                .get()
                .await()

            if (!snapshot.exists()) {
                return RestoreResult.Error("No group found for code \"$shareCode\".")
            }

            val data = snapshot.data ?: return RestoreResult.Error("The group data was empty.")

            val groupId = (data["createdAt"] as? Long) ?: System.currentTimeMillis()
            val group = GroupEntity(
                id = groupId,
                name = (data["name"] as? String ?: "Restored group") + "-restored",
                description = data["description"] as? String ?: "",
                currency = data["currency"] as? String ?: "EUR",
                createdAt = groupId
            )
            groupDao.upsertGroup(group)

            (data["members"] as? List<Map<String, Any?>>)?.forEach { m ->
                groupDao.upsertMember(
                    GroupMemberEntity(
                        id = (m["id"] as? Long) ?: 0L,
                        groupId = groupId,
                        name = m["name"] as? String ?: ""
                    )
                )
            }

            (data["expenses"] as? List<Map<String, Any?>>)?.forEach { e ->
                expenseDao.upsertExpense(
                    ExpenseEntity(
                        id = (e["id"] as? Long) ?: 0L,
                        groupId = groupId,
                        description = e["description"] as? String ?: "",
                        totalAmount = (e["totalAmount"] as? Number)?.toDouble() ?: 0.0,
                        paidByMemberId = (e["paidByMemberId"] as? Long) ?: 0L,
                        splitType = e["splitType"] as? String ?: "EQUAL",
                        createdAt = (e["createdAt"] as? Long) ?: System.currentTimeMillis()
                    )
                )
            }

            (data["expenseMembers"] as? List<Map<String, Any?>>)?.forEach { em ->
                expenseDao.upsertExpenseMember(
                    ExpenseMemberEntity(
                        id = (em["id"] as? Long) ?: 0L,
                        expenseId = (em["expenseId"] as? Long) ?: 0L,
                        memberId = (em["memberId"] as? Long) ?: 0L,
                        memberName = em["memberName"] as? String ?: "",
                        amountOwed = (em["amountOwed"] as? Number)?.toDouble() ?: 0.0
                    )
                )
            }

            RestoreResult.Success(group.name)
        } catch (e: Exception) {
            RestoreResult.Error(e.localizedMessage ?: "Restore failed.")
        }
    }
    private fun generateShareCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
