package com.example.model

enum class AgentPersona(val displayName: String, val description: String) {
    AUTONOMOUS("Autonomous Agent", "Executes all approved tools automatically without stopping."),
    HUMAN_IN_THE_LOOP("Human-in-the-Loop", "Pauses before sensitive actions (calendar, email, code) for user approval."),
    STRICT_INSPECTOR("Verbose Inspector", "Provides detailed step-by-step reasoning breakdown and tool schema debugging.")
}

enum class EngineType(val displayName: String) {
    LOCAL_RULE_ENGINE("Local Rule & Reasoning Engine"),
    GEMINI_LIVE_AI("Gemini AI API Engine")
}

data class AgentSettings(
    val persona: AgentPersona = AgentPersona.HUMAN_IN_THE_LOOP,
    val engineType: EngineType = EngineType.LOCAL_RULE_ENGINE,
    val reasoningDelayMs: Long = 600L, // Speed of simulation trace
    val systemPrompt: String = "You are an autonomous AI Agent assistant. Analyze user requests, decompose intent, construct logical step-by-step execution plans, call appropriate tools, and synthesize concise outcomes.",
    val showVerboseThinking: Boolean = true
)

data class PresetPrompt(
    val title: String,
    val subtitle: String,
    val iconName: String,
    val prompt: String
)

object PresetPrompts {
    val list = listOf(
        PresetPrompt(
            title = "Meeting & Weather",
            subtitle = "Multi-tool calendar & forecast check",
            iconName = "Event",
            prompt = "Schedule a team sync with Sarah tomorrow at 3 PM, and check the weather forecast for New York."
        ),
        PresetPrompt(
            title = "Calculate & Draft Email",
            subtitle = "Tip calculation + email synthesis",
            iconName = "Calculate",
            prompt = "Calculate a 15% tip on a $85.50 bill, then draft a thank-you email to Alex for hosting dinner."
        ),
        PresetPrompt(
            title = "Search & Set Note",
            subtitle = "Knowledge web search + reminder",
            iconName = "Search",
            prompt = "Search latest Android 16 features, summarize the top highlights, and save a high priority reminder."
        ),
        PresetPrompt(
            title = "Code Interpreter & Exec",
            subtitle = "Simulated code execution sandbox",
            iconName = "Code",
            prompt = "Write a Kotlin snippet to convert a list of temperatures from Fahrenheit to Celsius and evaluate the output."
        )
    )
}
