package com.example.model

data class ToolParameter(
    val name: String,
    val type: String, // String, Number, Boolean, List
    val description: String,
    val required: Boolean = true
)

data class AgentTool(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val iconName: String,
    val parameters: List<ToolParameter>,
    val isDangerousAction: Boolean = false, // If true, triggers Human-in-the-Loop in HITL mode
    var isEnabled: Boolean = true
)

object ToolRegistry {
    val CalendarTool = AgentTool(
        id = "calendar_create_event",
        name = "Calendar Manager",
        description = "Schedules events, checks calendar conflicts, and creates invites.",
        category = "Productivity",
        iconName = "Event",
        parameters = listOf(
            ToolParameter("title", "String", "Title of the event"),
            ToolParameter("datetime", "String", "Date and time (e.g. Tomorrow 3 PM)"),
            ToolParameter("attendees", "String", "Comma-separated list of attendees")
        ),
        isDangerousAction = true
    )

    val WeatherTool = AgentTool(
        id = "weather_get_forecast",
        name = "Weather Service",
        description = "Retrieves current weather, forecasts, and precipitation probability.",
        category = "Environment",
        iconName = "WbSunny",
        parameters = listOf(
            ToolParameter("location", "String", "City or region name"),
            ToolParameter("day", "String", "Target day (e.g. Today, Tomorrow, Saturday)")
        ),
        isDangerousAction = false
    )

    val CalculatorTool = AgentTool(
        id = "math_evaluate_expression",
        name = "Math & Financial Calc",
        description = "Evaluates arithmetic expressions, tip percentages, currency conversion.",
        category = "Computation",
        iconName = "Calculate",
        parameters = listOf(
            ToolParameter("expression", "String", "Formula or expression to evaluate"),
            ToolParameter("unit", "String", "Output unit or currency symbol (optional)", required = false)
        ),
        isDangerousAction = false
    )

    val SearchTool = AgentTool(
        id = "knowledge_search_web",
        name = "Web Knowledge Search",
        description = "Searches web indices for facts, reports, latest news, and statistics.",
        category = "Information",
        iconName = "Search",
        parameters = listOf(
            ToolParameter("query", "String", "Search query terms"),
            ToolParameter("filterDomain", "String", "Optional domain scope", required = false)
        ),
        isDangerousAction = false
    )

    val ReminderTool = AgentTool(
        id = "notes_create_reminder",
        name = "Reminder & Task Keeper",
        description = "Saves persistent reminders, todo items, or sticky task notes.",
        category = "Productivity",
        iconName = "Notifications",
        parameters = listOf(
            ToolParameter("taskText", "String", "Content of the reminder"),
            ToolParameter("priority", "String", "High, Medium, Low")
        ),
        isDangerousAction = false
    )

    val EmailTool = AgentTool(
        id = "email_draft_message",
        name = "Email Synthesizer",
        description = "Drafts formatted emails or messages and prepares them for dispatch.",
        category = "Communication",
        iconName = "Email",
        parameters = listOf(
            ToolParameter("recipient", "String", "Target recipient email or name"),
            ToolParameter("subject", "String", "Email subject line"),
            ToolParameter("body", "String", "Draft text content")
        ),
        isDangerousAction = true
    )

    val CodeInterpreterTool = AgentTool(
        id = "code_interpreter_eval",
        name = "Code Interpreter",
        description = "Executes isolated Kotlin/Python snippets for data processing and simulation.",
        category = "Development",
        iconName = "Code",
        parameters = listOf(
            ToolParameter("codeSnippet", "String", "Code snippet to run in sandbox"),
            ToolParameter("language", "String", "Kotlin or Python")
        ),
        isDangerousAction = true
    )

    fun getAllTools(): List<AgentTool> = listOf(
        CalendarTool,
        WeatherTool,
        CalculatorTool,
        SearchTool,
        ReminderTool,
        EmailTool,
        CodeInterpreterTool
    )
}
