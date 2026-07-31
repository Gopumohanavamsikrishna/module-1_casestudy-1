package com.example.model

enum class IntentCategory(val displayName: String, val iconName: String) {
    SCHEDULE_EVENT("Schedule & Calendar", "Event"),
    WEATHER_QUERY("Weather Forecast", "WbSunny"),
    MATH_CALCULATE("Math & Logic", "Calculate"),
    KNOWLEDGE_SEARCH("Knowledge Search", "Search"),
    TASK_REMINDER("Reminder & Notes", "Notifications"),
    EMAIL_DRAFT("Email & Messaging", "Email"),
    CODE_INTERPRETER("Code Interpreter", "Code"),
    COMPLEX_MULTI_TOOL("Multi-Tool Pipeline", "Hub"),
    UNKNOWN("General Intent", "Psychology")
}

data class ExtractedEntity(
    val key: String,
    val value: String,
    val entityType: String
)

data class AgentIntentResult(
    val category: IntentCategory,
    val confidence: Float, // e.g. 0.95
    val explanation: String,
    val entities: List<ExtractedEntity>,
    val suggestedTools: List<String>
)
