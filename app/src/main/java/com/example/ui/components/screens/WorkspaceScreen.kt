package com.example.ui.components.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgentSettings
import com.example.model.AgentTool
import com.example.model.WorkflowExecutionState
import com.example.model.WorkflowPhase
import com.example.ui.components.AgentHeader
import com.example.ui.components.ChainOfThoughtView
import com.example.ui.components.HumanApprovalCard
import com.example.ui.components.IntentDecompositionCard
import com.example.ui.components.PresetPromptBar
import com.example.ui.components.SynthesizedResultCard
import com.example.ui.components.ToolExecutionPipeline
import com.example.ui.theme.CyanPrimary

@Composable
fun WorkspaceScreen(
    workflowState: WorkflowExecutionState,
    settings: AgentSettings,
    enabledTools: List<AgentTool>,
    promptInput: String,
    onPromptChange: (String) -> Unit,
    onExecute: () -> Unit,
    onApproveAction: () -> Unit,
    onRejectAction: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isRunning = workflowState.phase != WorkflowPhase.IDLE && workflowState.phase != WorkflowPhase.COMPLETED && workflowState.phase != WorkflowPhase.FAILED

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Agent Header Status
        AgentHeader(
            settings = settings,
            activePhase = workflowState.phase,
            enabledToolCount = enabledTools.count { it.isEnabled }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Preset Prompts Carousel
        PresetPromptBar(
            onSelectPreset = { preset ->
                onPromptChange(preset.prompt)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Input Box (Bento Card style)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "AGENT TASK REQUEST",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = promptInput,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text("Describe what you want the AI agent to do...")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prompt_input_field"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onReset,
                        enabled = !isRunning,
                        modifier = Modifier.testTag("reset_agent_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Workflow",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onExecute,
                        enabled = promptInput.isNotBlank() && !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("execute_workflow_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reasoning...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RUN AGENT WORKFLOW", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Live Workflow Execution Trace View
        if (workflowState.phase != WorkflowPhase.IDLE) {

            // Step 1: Intent & Entities
            workflowState.intentResult?.let { intent ->
                IntentDecompositionCard(intentResult = intent)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Step 2: Chain-of-Thought Reasoning
            if (workflowState.thinkingSteps.isNotEmpty()) {
                ChainOfThoughtView(
                    thinkingSteps = workflowState.thinkingSteps,
                    isReasoningPhase = workflowState.phase == WorkflowPhase.REASONING
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Step 3: Tool Pipeline
            if (workflowState.toolCalls.isNotEmpty()) {
                ToolExecutionPipeline(toolCalls = workflowState.toolCalls)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Human Approval Interception
            if (workflowState.phase == WorkflowPhase.WAITING_HUMAN_APPROVAL && workflowState.pendingApprovalToolCall != null) {
                HumanApprovalCard(
                    pendingToolCall = workflowState.pendingApprovalToolCall,
                    onApprove = onApproveAction,
                    onReject = onRejectAction
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Step 4: Final Outcome
            AnimatedVisibility(visible = workflowState.phase == WorkflowPhase.COMPLETED && workflowState.finalResponseText.isNotBlank()) {
                SynthesizedResultCard(
                    finalResponse = workflowState.finalResponseText,
                    executionTimeMs = workflowState.totalTimeMs
                )
            }
        }
    }
}
