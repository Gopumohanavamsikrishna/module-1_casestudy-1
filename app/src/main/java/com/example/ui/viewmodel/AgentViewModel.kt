package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.WorkflowRepository
import com.example.engine.AgentEngine
import com.example.model.AgentPersona
import com.example.model.AgentSettings
import com.example.model.AgentTool
import com.example.model.EngineType
import com.example.model.ToolRegistry
import com.example.model.WorkflowExecutionState
import com.example.model.WorkflowPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AgentViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkflowRepository
    private val agentEngine = AgentEngine()

    val historyState: StateFlow<List<WorkflowExecutionState>>

    private val _workflowState = MutableStateFlow(WorkflowExecutionState())
    val workflowState: StateFlow<WorkflowExecutionState> = _workflowState.asStateFlow()

    private val _registeredTools = MutableStateFlow<List<AgentTool>>(ToolRegistry.getAllTools())
    val registeredTools: StateFlow<List<AgentTool>> = _registeredTools.asStateFlow()

    private val _settings = MutableStateFlow(AgentSettings())
    val settings: StateFlow<AgentSettings> = _settings.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = WorkflowRepository(database.workflowDao())
        historyState = repository.allHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun onPromptChanged(newText: String) {
        _promptInput.value = newText
    }

    fun executePrompt(promptText: String = _promptInput.value) {
        if (promptText.isBlank()) return

        viewModelScope.launch(Dispatchers.Default) {
            agentEngine.executeWorkflow(
                prompt = promptText.trim(),
                settings = _settings.value,
                enabledTools = _registeredTools.value
            ).collect { state ->
                _workflowState.value = state

                // Automatically save to Room DB when workflow reaches COMPLETED phase
                if (state.phase == WorkflowPhase.COMPLETED) {
                    repository.saveWorkflowState(state)
                }
            }
        }
    }

    fun approvePendingAction() {
        val currentState = _workflowState.value
        if (currentState.phase != WorkflowPhase.WAITING_HUMAN_APPROVAL) return

        viewModelScope.launch(Dispatchers.Default) {
            agentEngine.resumeAfterApproval(
                currentState = currentState,
                approved = true,
                settings = _settings.value,
                enabledTools = _registeredTools.value
            ).collect { updatedState ->
                _workflowState.value = updatedState
                if (updatedState.phase == WorkflowPhase.COMPLETED) {
                    repository.saveWorkflowState(updatedState)
                }
            }
        }
    }

    fun rejectPendingAction() {
        val currentState = _workflowState.value
        if (currentState.phase != WorkflowPhase.WAITING_HUMAN_APPROVAL) return

        viewModelScope.launch(Dispatchers.Default) {
            agentEngine.resumeAfterApproval(
                currentState = currentState,
                approved = false,
                settings = _settings.value,
                enabledTools = _registeredTools.value
            ).collect { updatedState ->
                _workflowState.value = updatedState
                if (updatedState.phase == WorkflowPhase.COMPLETED) {
                    repository.saveWorkflowState(updatedState)
                }
            }
        }
    }

    fun toggleToolEnabled(toolId: String) {
        val updated = _registeredTools.value.map { tool ->
            if (tool.id == toolId) tool.copy(isEnabled = !tool.isEnabled) else tool
        }
        _registeredTools.value = updated
    }

    fun updatePersona(persona: AgentPersona) {
        _settings.value = _settings.value.copy(persona = persona)
    }

    fun updateEngineType(engineType: EngineType) {
        _settings.value = _settings.value.copy(engineType = engineType)
    }

    fun updateReasoningDelay(delayMs: Long) {
        _settings.value = _settings.value.copy(reasoningDelayMs = delayMs)
    }

    fun updateSystemPrompt(prompt: String) {
        _settings.value = _settings.value.copy(systemPrompt = prompt)
    }

    fun resetWorkflowState() {
        _workflowState.value = WorkflowExecutionState()
    }

    fun loadHistoryState(historyItem: WorkflowExecutionState) {
        _workflowState.value = historyItem
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
