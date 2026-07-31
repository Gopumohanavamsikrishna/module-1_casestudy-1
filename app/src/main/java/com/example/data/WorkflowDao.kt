package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflow_history ORDER BY timestamp DESC")
    fun getAllWorkflows(): Flow<List<WorkflowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflow(workflow: WorkflowEntity)

    @Query("DELETE FROM workflow_history WHERE id = :id")
    suspend fun deleteWorkflowById(id: String)

    @Query("DELETE FROM workflow_history")
    suspend fun clearAllHistory()
}
