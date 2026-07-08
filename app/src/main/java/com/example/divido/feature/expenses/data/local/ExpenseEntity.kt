package com.example.divido.feature.expenses.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.divido.feature.groups.data.local.GroupEntity

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val groupId: Long,
    val description: String,
    val totalAmount: Double,
    val paidByMemberId: Long,
    val splitType: String = "EQUAL",
    val receiptPhotoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)