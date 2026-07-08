package com.example.divido.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.divido.feature.expenses.data.local.ExpenseEntity
import com.example.divido.feature.expenses.data.local.ExpenseMemberEntity
import com.example.divido.feature.groups.data.local.GroupEntity
import com.example.divido.feature.groups.data.local.GroupMemberEntity

@Database(
    entities = [
        GroupEntity::class,
        GroupMemberEntity::class,
        ExpenseEntity::class,
        ExpenseMemberEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class DividoDatabase : RoomDatabase() {

    abstract fun groupDao(): com.example.divido.feature.groups.data.local.GroupDao
    abstract fun expenseDao(): com.example.divido.feature.expenses.data.local.ExpenseDao

    companion object {
        @Volatile
        private var instance: DividoDatabase? = null

        fun getDatabase(context: Context): DividoDatabase {
            return instance ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    DividoDatabase::class.java,
                    "divido_database"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}