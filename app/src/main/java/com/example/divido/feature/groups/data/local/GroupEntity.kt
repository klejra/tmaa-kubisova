package com.example.divido.feature.groups.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val currency: String = "EUR",
    val createdAt: Long = System.currentTimeMillis()
)
