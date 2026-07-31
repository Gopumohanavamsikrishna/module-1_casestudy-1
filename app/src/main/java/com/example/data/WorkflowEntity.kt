package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workflow_history")
data class WorkflowEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val prompt: String,
    val intentCategory: String,
    val confidence: Float,
    val toolCount: Int,
    val executionTimeMs: Long,
    val status: String,
    val thinkingStepsJson: String,
    val toolCallsJson: String,
    val finalResponse: String
)
