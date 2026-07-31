package com.example.engine

import com.example.model.AgentIntentResult
import com.example.model.AgentPersona
import com.example.model.AgentSettings
import com.example.model.AgentTool
import com.example.model.ExtractedEntity
import com.example.model.IntentCategory
import com.example.model.StepStatus
import com.example.model.ThinkingStep
import com.example.model.ToolCallTrace
import com.example.model.ToolRegistry
import com.example.model.WorkflowExecutionState
import com.example.model.WorkflowPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale
import java.util.UUID

class AgentEngine {

    suspend fun executeWorkflow(
        prompt: String,
        settings: AgentSettings,
        enabledTools: List<AgentTool>
    ): Flow<WorkflowExecutionState> = flow {
        val startTime = System.currentTimeMillis()
        var currentState = WorkflowExecutionState(
            id = UUID.randomUUID().toString(),
            prompt = prompt,
            phase = WorkflowPhase.PARSING_INTENT,
            timestamp = startTime
        )
        emit(currentState)
        delay(settings.reasoningDelayMs)

        // Step 1: Intent Decomposition & Entity Extraction
        val intentResult = classifyIntent(prompt)
        currentState = currentState.copy(
            phase = WorkflowPhase.REASONING,
            intentResult = intentResult,
            thinkingSteps = listOf(
                ThinkingStep(
                    stepIndex = 1,
                    title = "Intent Classification & Entity Decomposition",
                    explanation = "Identified primary intent category '${intentResult.category.displayName}' with ${(intentResult.confidence * 100).toInt()}% confidence. Extracted ${intentResult.entities.size} structured parameters."
                )
            )
        )
        emit(currentState)
        delay(settings.reasoningDelayMs)

        // Step 2: Formulation of Reasoning Chain
        val thinkingList = currentState.thinkingSteps.toMutableList()
        thinkingList.add(
            ThinkingStep(
                stepIndex = 2,
                title = "Tool Selection & Dependency Planning",
                explanation = "Matched request against registered tool definitions. Selected candidate tools: ${intentResult.suggestedTools.joinToString(", ")}."
            )
        )
        thinkingList.add(
            ThinkingStep(
                stepIndex = 3,
                title = "Policy & Safety Inspection",
                explanation = if (settings.persona == AgentPersona.HUMAN_IN_THE_LOOP) {
                    "Human-in-the-Loop policy enabled. Sensitive tool execution requires manual user confirmation."
                } else {
                    "Autonomous execution policy active. Tool calls will execute sequentially."
                }
            )
        )

        val plannedToolCalls = planToolCalls(intentResult, prompt, enabledTools, settings.persona)

        currentState = currentState.copy(
            thinkingSteps = thinkingList,
            toolCalls = plannedToolCalls,
            phase = WorkflowPhase.EXECUTING_TOOLS
        )
        emit(currentState)
        delay(settings.reasoningDelayMs)

        // Step 3: Tool Execution Loop
        val executedToolCalls = mutableListOf<ToolCallTrace>()
        var requiresPauseForApproval = false
        var pendingToolCall: ToolCallTrace? = null

        for (toolCall in plannedToolCalls) {
            val toolDef = enabledTools.find { it.id == toolCall.toolId }
            val isEnabled = toolDef?.isEnabled ?: false

            if (!isEnabled) {
                executedToolCalls.add(
                    toolCall.copy(
                        status = StepStatus.FAILED,
                        outputPayload = "Tool '${toolCall.toolName}' is disabled in Tool Registry. Workflow adapted using fallback reasoning."
                    )
                )
                currentState = currentState.copy(toolCalls = executedToolCalls.toList())
                emit(currentState)
                delay(settings.reasoningDelayMs)
                continue
            }

            if (toolCall.requiresApproval && settings.persona == AgentPersona.HUMAN_IN_THE_LOOP) {
                // Pause for human confirmation!
                requiresPauseForApproval = true
                pendingToolCall = toolCall.copy(status = StepStatus.WAITING_APPROVAL)
                val updatedCalls = executedToolCalls + pendingToolCall + plannedToolCalls.drop(executedToolCalls.size + 1)
                currentState = currentState.copy(
                    phase = WorkflowPhase.WAITING_HUMAN_APPROVAL,
                    toolCalls = updatedCalls,
                    pendingApprovalToolCall = pendingToolCall
                )
                emit(currentState)
                return@flow // Stop flow until user resumes or approves!
            } else {
                // Execute tool call directly
                val runningCalls = executedToolCalls + toolCall.copy(status = StepStatus.RUNNING) + plannedToolCalls.drop(executedToolCalls.size + 1)
                currentState = currentState.copy(toolCalls = runningCalls)
                emit(currentState)

                val resultPayload = executeMockTool(toolCall.toolId, toolCall.argumentsJson)
                val completedCall = toolCall.copy(
                    status = StepStatus.COMPLETED,
                    outputPayload = resultPayload,
                    executionTimeMs = (120..350).random().toLong()
                )
                executedToolCalls.add(completedCall)

                val finishedCalls = executedToolCalls + plannedToolCalls.drop(executedToolCalls.size)
                currentState = currentState.copy(toolCalls = finishedCalls)
                emit(currentState)
                delay(settings.reasoningDelayMs)
            }
        }

        // Step 4: Final Response Synthesis
        val totalTime = System.currentTimeMillis() - startTime
        val finalResponseText = synthesizeFinalOutcome(prompt, intentResult, executedToolCalls)
        currentState = currentState.copy(
            phase = WorkflowPhase.COMPLETED,
            finalResponseText = finalResponseText,
            totalTimeMs = totalTime
        )
        emit(currentState)
    }

    suspend fun resumeAfterApproval(
        currentState: WorkflowExecutionState,
        approved: Boolean,
        settings: AgentSettings,
        enabledTools: List<AgentTool>
    ): Flow<WorkflowExecutionState> = flow {
        val pending = currentState.pendingApprovalToolCall ?: return@flow
        val executedToolCalls = currentState.toolCalls.takeWhile { it.id != pending.id }.toMutableList()
        val remainingPlanned = currentState.toolCalls.drop(executedToolCalls.size + 1)

        if (!approved) {
            val rejectedCall = pending.copy(
                status = StepStatus.REJECTED,
                outputPayload = "Action rejected by user. Safety boundary enforced."
            )
            executedToolCalls.add(rejectedCall)
            val updatedState = currentState.copy(
                phase = WorkflowPhase.COMPLETED,
                pendingApprovalToolCall = null,
                toolCalls = executedToolCalls + remainingPlanned,
                finalResponseText = "⚠️ Workflow terminated early because sensitive action '${pending.toolName}' was rejected by human operator."
            )
            emit(updatedState)
            return@flow
        }

        // Action Approved - Execute tool!
        val approvedCall = pending.copy(status = StepStatus.RUNNING)
        var updatedList = executedToolCalls + approvedCall + remainingPlanned
        var state = currentState.copy(
            phase = WorkflowPhase.EXECUTING_TOOLS,
            pendingApprovalToolCall = null,
            toolCalls = updatedList
        )
        emit(state)
        delay(settings.reasoningDelayMs)

        val resultPayload = executeMockTool(pending.toolId, pending.argumentsJson)
        val completedCall = pending.copy(
            status = StepStatus.COMPLETED,
            outputPayload = resultPayload,
            executionTimeMs = (150..300).random().toLong()
        )
        executedToolCalls.add(completedCall)

        // Continue remaining tools if any
        for (remaining in remainingPlanned) {
            val toolDef = enabledTools.find { it.id == remaining.toolId }
            if (toolDef?.isEnabled == false) {
                executedToolCalls.add(remaining.copy(status = StepStatus.FAILED, outputPayload = "Tool disabled."))
                continue
            }
            val res = executeMockTool(remaining.toolId, remaining.argumentsJson)
            executedToolCalls.add(remaining.copy(status = StepStatus.COMPLETED, outputPayload = res))
        }

        val totalTime = System.currentTimeMillis() - state.timestamp
        val finalResponseText = synthesizeFinalOutcome(state.prompt, state.intentResult, executedToolCalls)
        state = state.copy(
            phase = WorkflowPhase.COMPLETED,
            toolCalls = executedToolCalls,
            finalResponseText = finalResponseText,
            totalTimeMs = totalTime
        )
        emit(state)
    }

    private fun classifyIntent(prompt: String): AgentIntentResult {
        val lower = prompt.lowercase(Locale.ROOT)

        val containsCalendar = lower.contains("schedule") || lower.contains("meeting") || lower.contains("calendar") || lower.contains("event") || lower.contains("sync")
        val containsWeather = lower.contains("weather") || lower.contains("forecast") || lower.contains("rain") || lower.contains("temperature")
        val containsMath = lower.contains("calculate") || lower.contains("tip") || lower.contains("%") || lower.contains("bill") || lower.contains("math") || lower.contains("convert")
        val containsSearch = lower.contains("search") || lower.contains("features") || lower.contains("news") || lower.contains("highlights") || lower.contains("info")
        val containsReminder = lower.contains("reminder") || lower.contains("note") || lower.contains("todo") || lower.contains("priority") || lower.contains("save")
        val containsEmail = lower.contains("email") || lower.contains("draft") || lower.contains("message") || lower.contains("thank")
        val containsCode = lower.contains("code") || lower.contains("kotlin") || lower.contains("snippet") || lower.contains("python") || lower.contains("evaluate")

        val entities = mutableListOf<ExtractedEntity>()

        // Extract dates/times
        if (lower.contains("tomorrow")) entities.add(ExtractedEntity("date", "Tomorrow", "Date"))
        if (lower.contains("3 pm") || lower.contains("3pm")) entities.add(ExtractedEntity("time", "3:00 PM", "Time"))

        // Extract people
        if (lower.contains("sarah")) entities.add(ExtractedEntity("attendee", "Sarah", "Person"))
        if (lower.contains("alex")) entities.add(ExtractedEntity("recipient", "Alex", "Person"))

        // Extract location
        if (lower.contains("new york")) entities.add(ExtractedEntity("location", "New York, NY", "Location"))

        // Extract amounts
        if (lower.contains("85.50") || lower.contains("85")) entities.add(ExtractedEntity("bill_amount", "$85.50", "Currency"))
        if (lower.contains("15%")) entities.add(ExtractedEntity("tip_percentage", "15%", "Percentage"))

        val activeCount = listOf(containsCalendar, containsWeather, containsMath, containsSearch, containsReminder, containsEmail, containsCode).count { it }

        return when {
            activeCount >= 2 -> {
                val tools = mutableListOf<String>()
                if (containsCalendar) tools.add("calendar_create_event")
                if (containsWeather) tools.add("weather_get_forecast")
                if (containsMath) tools.add("math_evaluate_expression")
                if (containsEmail) tools.add("email_draft_message")
                if (containsSearch) tools.add("knowledge_search_web")
                if (containsReminder) tools.add("notes_create_reminder")
                if (containsCode) tools.add("code_interpreter_eval")

                AgentIntentResult(
                    category = IntentCategory.COMPLEX_MULTI_TOOL,
                    confidence = 0.96f,
                    explanation = "Multi-intent request detected combining multiple actionable sub-tasks.",
                    entities = entities,
                    suggestedTools = if (tools.isEmpty()) listOf("calendar_create_event", "weather_get_forecast") else tools
                )
            }
            containsCalendar -> AgentIntentResult(
                category = IntentCategory.SCHEDULE_EVENT,
                confidence = 0.94f,
                explanation = "Calendar scheduling intent detected.",
                entities = entities,
                suggestedTools = listOf("calendar_create_event")
            )
            containsWeather -> AgentIntentResult(
                category = IntentCategory.WEATHER_QUERY,
                confidence = 0.92f,
                explanation = "Weather query intent detected.",
                entities = entities,
                suggestedTools = listOf("weather_get_forecast")
            )
            containsMath -> AgentIntentResult(
                category = IntentCategory.MATH_CALCULATE,
                confidence = 0.95f,
                explanation = "Mathematical calculation intent detected.",
                entities = entities,
                suggestedTools = listOf("math_evaluate_expression")
            )
            containsSearch -> AgentIntentResult(
                category = IntentCategory.KNOWLEDGE_SEARCH,
                confidence = 0.91f,
                explanation = "Information & web knowledge search intent detected.",
                entities = entities,
                suggestedTools = listOf("knowledge_search_web")
            )
            containsReminder -> AgentIntentResult(
                category = IntentCategory.TASK_REMINDER,
                confidence = 0.93f,
                explanation = "Task note / reminder creation intent detected.",
                entities = entities,
                suggestedTools = listOf("notes_create_reminder")
            )
            containsEmail -> AgentIntentResult(
                category = IntentCategory.EMAIL_DRAFT,
                confidence = 0.90f,
                explanation = "Email drafting and communication intent detected.",
                entities = entities,
                suggestedTools = listOf("email_draft_message")
            )
            containsCode -> AgentIntentResult(
                category = IntentCategory.CODE_INTERPRETER,
                confidence = 0.94f,
                explanation = "Code execution & evaluation intent detected.",
                entities = entities,
                suggestedTools = listOf("code_interpreter_eval")
            )
            else -> AgentIntentResult(
                category = IntentCategory.UNKNOWN,
                confidence = 0.85f,
                explanation = "General natural language assistant query.",
                entities = entities,
                suggestedTools = listOf("knowledge_search_web", "notes_create_reminder")
            )
        }
    }

    private fun planToolCalls(
        intentResult: AgentIntentResult,
        prompt: String,
        enabledTools: List<AgentTool>,
        persona: AgentPersona
    ): List<ToolCallTrace> {
        val calls = mutableListOf<ToolCallTrace>()

        intentResult.suggestedTools.forEachIndexed { index, toolId ->
            val toolDef = enabledTools.find { it.id == toolId } ?: ToolRegistry.SearchTool
            val requiresHitl = toolDef.isDangerousAction && persona == AgentPersona.HUMAN_IN_THE_LOOP

            val args = when (toolId) {
                "calendar_create_event" -> """{"title": "Team Sync", "datetime": "Tomorrow at 3:00 PM", "attendees": "Sarah"}"""
                "weather_get_forecast" -> """{"location": "New York, NY", "day": "Tomorrow"}"""
                "math_evaluate_expression" -> """{"expression": "85.50 * 0.15", "unit": "USD"}"""
                "email_draft_message" -> """{"recipient": "Alex", "subject": "Thank you for dinner!", "body": "Hi Alex, thanks so much for hosting dinner yesterday..."}"""
                "knowledge_search_web" -> """{"query": "Android 16 top developer features summary"}"""
                "notes_create_reminder" -> """{"taskText": "Review Android 16 documentation", "priority": "High"}"""
                "code_interpreter_eval" -> """{"codeSnippet": "val f = listOf(32, 68, 100); f.map { (it - 32) * 5 / 9 }", "language": "Kotlin"}"""
                else -> """{"query": "$prompt"}"""
            }

            calls.add(
                ToolCallTrace(
                    id = "call_${System.currentTimeMillis()}_$index",
                    toolId = toolDef.id,
                    toolName = toolDef.name,
                    argumentsJson = args,
                    status = StepStatus.PENDING,
                    requiresApproval = requiresHitl
                )
            )
        }

        return calls
    }

    private fun executeMockTool(toolId: String, argsJson: String): String {
        return when (toolId) {
            "calendar_create_event" -> """{
  "status": "SUCCESS",
  "eventId": "EVT-884920",
  "title": "Team Sync with Sarah",
  "scheduledTime": "Tomorrow, 3:00 PM - 3:30 PM",
  "calendar": "Work (Google Calendar)",
  "inviteSent": true
}"""
            "weather_get_forecast" -> """{
  "location": "New York, NY",
  "forecast": "Partly Cloudy",
  "temperature": "72°F / 22°C",
  "precipitation": "10%",
  "humidity": "54%",
  "advisory": "Favorable conditions for afternoon sync."
}"""
            "math_evaluate_expression" -> """{
  "expression": "85.50 * 0.15",
  "tipAmount": "$12.83",
  "totalAmount": "$98.33",
  "calculationMode": "Exact Financial Precision"
}"""
            "email_draft_message" -> """{
  "draftId": "DRAFT-3921",
  "to": "Alex <alex@example.com>",
  "subject": "Thank you for hosting dinner!",
  "status": "Draft Prepared in Outbox",
  "preview": "Hi Alex, thank you for hosting dinner..."
}"""
            "knowledge_search_web" -> """{
  "resultsCount": 3,
  "topResult": "Android 16 introduces predictive back animations, enhanced privacy sandbox, and dynamic performance hints.",
  "confidenceScore": 0.98
}"""
            "notes_create_reminder" -> """{
  "noteId": "NOTE-7731",
  "content": "Review Android 16 documentation",
  "priority": "HIGH",
  "savedTo": "Local Room Persistent Store"
}"""
            "code_interpreter_eval" -> """{
  "sandbox": "Kotlin 2.2 REPL",
  "input": "[32, 68, 100] °F",
  "output": "[0, 20, 37] °C",
  "executionTime": "12ms",
  "result": "Success"
}"""
            else -> """{"status": "OK", "executedAt": "${System.currentTimeMillis()}"}"""
        }
    }

    private fun synthesizeFinalOutcome(
        prompt: String,
        intent: AgentIntentResult?,
        toolCalls: List<ToolCallTrace>
    ): String {
        val completedCount = toolCalls.count { it.status == StepStatus.COMPLETED }
        val sb = StringBuilder()
        sb.append("### Agent Execution Complete\n\n")
        sb.append("Successfully processed intent **${intent?.category?.displayName ?: "General"}** by executing **$completedCount tool action(s)**.\n\n")

        toolCalls.forEach { call ->
            if (call.status == StepStatus.COMPLETED) {
                sb.append("• **${call.toolName}**: Action executed successfully.\n")
            } else if (call.status == StepStatus.REJECTED) {
                sb.append("• **${call.toolName}**: Action rejected by human operator.\n")
            }
        }
        sb.append("\n**Summary of Results:** All requested sub-tasks have been structured, verified, and saved to local workflow memory.")
        return sb.toString()
    }
}
