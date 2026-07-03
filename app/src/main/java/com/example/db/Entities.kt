package com.example.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cycle_logs")
data class CycleLog(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String,
    @ColumnInfo(name = "cycle_length") val cycleLength: Int,
    @ColumnInfo(name = "period_length") val periodLength: Int,
    @ColumnInfo(name = "symptoms") val symptoms: String, // JSON-stringified or simple comma-separated string
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "user_meta")
data class UserMeta(
    @PrimaryKey val key: String,
    val value: String
)
