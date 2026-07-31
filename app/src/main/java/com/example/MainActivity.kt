package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.screens.HistoryScreen
import com.example.ui.components.screens.SettingsScreen
import com.example.ui.components.screens.ToolRegistryScreen
import com.example.ui.components.screens.WorkspaceScreen
import com.example.ui.theme.AgentWorkflowTheme
import com.example.ui.theme.CyanPrimary
import com.example.ui.viewmodel.AgentViewModel

enum class NavigationTab(val title: String, val icon: ImageVector) {
    WORKSPACE("Workspace", Icons.Default.AutoAwesome),
    TOOLS("Tools", Icons.Default.Build),
    HISTORY("History", Icons.Default.History),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgentWorkflowTheme {
                AgentAppContent()
            }
        }
    }
}

@Composable
fun AgentAppContent(viewModel: AgentViewModel = viewModel()) {
    val workflowState by viewModel.workflowState.collectAsStateWithLifecycle()
    val registeredTools by viewModel.registeredTools.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val promptInput by viewModel.promptInput.collectAsStateWithLifecycle()
    val historyList by viewModel.historyState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(NavigationTab.WORKSPACE) }
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("bottom_navigation_bar"),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.title) },
                            label = { Text(text = tab.title, fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("navigation_rail")
                ) {
                    NavigationTab.values().forEach { tab ->
                        NavigationRailItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.title) },
                            label = { Text(text = tab.title) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    NavigationTab.WORKSPACE -> WorkspaceScreen(
                        workflowState = workflowState,
                        settings = settings,
                        enabledTools = registeredTools,
                        promptInput = promptInput,
                        onPromptChange = viewModel::onPromptChanged,
                        onExecute = viewModel::executePrompt,
                        onApproveAction = viewModel::approvePendingAction,
                        onRejectAction = viewModel::rejectPendingAction,
                        onReset = viewModel::resetWorkflowState
                    )
                    NavigationTab.TOOLS -> ToolRegistryScreen(
                        tools = registeredTools,
                        onToggleTool = viewModel::toggleToolEnabled
                    )
                    NavigationTab.HISTORY -> HistoryScreen(
                        historyList = historyList,
                        onSelectHistoryItem = { item ->
                            viewModel.loadHistoryState(item)
                            currentTab = NavigationTab.WORKSPACE
                        },
                        onDeleteItem = viewModel::deleteHistoryItem,
                        onClearAll = viewModel::clearHistory
                    )
                    NavigationTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onPersonaChange = viewModel::updatePersona,
                        onEngineChange = viewModel::updateEngineType,
                        onDelayChange = viewModel::updateReasoningDelay,
                        onSystemPromptChange = viewModel::updateSystemPrompt
                    )
                }
            }
        }
    }
}
