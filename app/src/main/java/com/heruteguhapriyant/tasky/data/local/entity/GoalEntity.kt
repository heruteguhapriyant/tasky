package com.heruteguhapriyant.tasky.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.heruteguhapriyant.tasky.domain.model.GoalStatus

@Entity(
    tableName = "goals",
    indices = [
        Index(value = ["status"]),
        Index(value = ["targetDate"])
    ]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String? = null,
    val targetDate: Long? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

