package com.example.model

enum class StepStatus {
    PENDING,
    RUNNING,
    WAITING_APPROVAL,
    COMPLETED,
    REJECTED,
    FAILED
}

data class ThinkingStep(
    val stepIndex: Int,
    val title: String,
    val explanation: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ToolCallTrace(
    val id: String,
    val toolId: String,
    val toolName: String,
    val argumentsJson: String,
    val status: StepStatus,
    val outputPayload: String = "",
    val executionTimeMs: Long = 0,
    val requiresApproval: Boolean = false
)

enum class WorkflowPhase {
    IDLE,
    PARSING_INTENT,
    REASONING,
    EXECUTING_TOOLS,
    WAITING_HUMAN_APPROVAL,
    COMPLETED,
    CANCELLED,
    FAILED
}

data class WorkflowExecutionState(
    val id: String = System.currentTimeMillis().toString(),
    val prompt: String = "",
    val phase: WorkflowPhase = WorkflowPhase.IDLE,
    val intentResult: AgentIntentResult? = null,
    val thinkingSteps: List<ThinkingStep> = emptyList(),
    val toolCalls: List<ToolCallTrace> = emptyList(),
    val pendingApprovalToolCall: ToolCallTrace? = null,
    val finalResponseText: String = "",
    val totalTimeMs: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
)
