package com.heruteguhapriyant.tasky.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.heruteguhapriyant.tasky.domain.model.RepeatType

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["isEnabled"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val taskId: Int? = null,
    val title: String,
    val hour: Int,
    val minute: Int,
    val triggerAtMillis: Long? = null,
    val repeatType: RepeatType = RepeatType.ONCE,
    val repeatDays: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

