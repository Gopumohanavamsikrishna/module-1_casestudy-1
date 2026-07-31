package com.example.data

import com.example.model.AgentIntentResult
import com.example.model.IntentCategory
import com.example.model.StepStatus
import com.example.model.ThinkingStep
import com.example.model.ToolCallTrace
import com.example.model.WorkflowExecutionState
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkflowRepository(private val dao: WorkflowDao) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val thinkingListType = Types.newParameterizedType(List::class.java, ThinkingStep::class.java)
    private val thinkingAdapter = moshi.adapter<List<ThinkingStep>>(thinkingListType)

    private val toolCallListType = Types.newParameterizedType(List::class.java, ToolCallTrace::class.java)
    private val toolCallAdapter = moshi.adapter<List<ToolCallTrace>>(toolCallListType)

    val allHistory: Flow<List<WorkflowExecutionState>> = dao.getAllWorkflows().map { list ->
        list.map { entity ->
            val thinkingSteps = try {
                thinkingAdapter.fromJson(entity.thinkingStepsJson) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            val toolCalls = try {
                toolCallAdapter.fromJson(entity.toolCallsJson) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }

            WorkflowExecutionState(
                id = entity.id,
                prompt = entity.prompt,
                intentResult = AgentIntentResult(
                    category = try { IntentCategory.valueOf(entity.intentCategory) } catch (e: Exception) { IntentCategory.UNKNOWN },
                    confidence = entity.confidence,
                    explanation = "Restored from persistent workflow log.",
                    entities = emptyList(),
                    suggestedTools = toolCalls.map { it.toolId }
                ),
                thinkingSteps = thinkingSteps,
                toolCalls = toolCalls,
                finalResponseText = entity.finalResponse,
                totalTimeMs = entity.executionTimeMs,
                timestamp = entity.timestamp
            )
        }
    }

    suspend fun saveWorkflowState(state: WorkflowExecutionState) {
        val thinkingJson = try { thinkingAdapter.toJson(state.thinkingSteps) } catch (e: Exception) { "[]" }
        val toolCallsJson = try { toolCallAdapter.toJson(state.toolCalls) } catch (e: Exception) { "[]" }

        val entity = WorkflowEntity(
            id = state.id,
            timestamp = state.timestamp,
            prompt = state.prompt,
            intentCategory = state.intentResult?.category?.name ?: IntentCategory.UNKNOWN.name,
            confidence = state.intentResult?.confidence ?: 1.0f,
            toolCount = state.toolCalls.size,
            executionTimeMs = state.totalTimeMs,
            status = state.phase.name,
            thinkingStepsJson = thinkingJson,
            toolCallsJson = toolCallsJson,
            finalResponse = state.finalResponseText
        )
        dao.insertWorkflow(entity)
    }

    suspend fun deleteHistoryItem(id: String) {
        dao.deleteWorkflowById(id)
    }

    suspend fun clearHistory() {
        dao.clearAllHistory()
    }
}
