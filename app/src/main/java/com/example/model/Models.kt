package com.example.model

import androidx.compose.runtime.Immutable

enum class StudioTab(val label: String, val tag: String) {
    WORKSPACE("Console", "tab_workspace"),
    SKILLS("Skills", "tab_skills"),
    STORE("Store", "tab_store")
}

enum class EngineMode(val label: String, val shortLabel: String) {
    SHELL("Local Shell", "SH"),
    API("Agent API", "API")
}

enum class AgentPhase(val label: String) {
    IDLE("Ready"),
    THINKING("Thinking…"),
    STREAMING("Streaming"),
    EXECUTING("Running Shell"),
    ERROR("Attention")
}

enum class SkillFormat(val extension: String, val label: String) {
    MARKDOWN("md", "MD"),
    JSON("json", "JSON"),
    YAML("yaml", "YAML");

    companion object {
        fun fromFilename(name: String): SkillFormat {
            return when (name.substringAfterLast('.', "").lowercase()) {
                "json" -> JSON
                "yaml", "yml" -> YAML
                else -> MARKDOWN
            }
        }
    }
}

@Immutable
data class LocalSkill(
    val id: String,
    val fileName: String,
    val title: String,
    val description: String,
    val author: String,
    val category: String,
    val format: SkillFormat,
    val content: String,
    val sizeBytes: Long,
    val updatedAtMillis: Long,
    val isActive: Boolean = false,
    val sourceRepo: String? = null
)

@Immutable
data class RemoteSkillRepo(
    val id: Long,
    val fullName: String,
    val name: String,
    val ownerLogin: String,
    val description: String,
    val stars: Int,
    val forks: Int,
    val language: String?,
    val defaultBranch: String,
    val htmlUrl: String,
    val topics: List<String>,
    val updatedAt: String
)

enum class InstallState {
    IDLE,
    DOWNLOADING,
    INSTALLED,
    FAILED
}

enum class StoreCategory(val label: String, val querySuffix: String) {
    ALL("All", "opencode OR \"SKILL.md\" OR \"agent skill\" OR \"llm prompt\""),
    ANDROID("Android", "android kotlin compose skill OR prompt OR agent"),
    PYTHON("Python", "python agent skill OR \"SKILL.md\" OR opencode"),
    TERMUX("Termux", "termux cli shell automation script"),
    DEBUGGING("Debugging", "debugging code-review analyzer agent"),
    UI_UX("UI/UX", "ui ux design system prompt skill")
}

enum class EntryRole {
    SYSTEM,
    USER,
    AGENT,
    SHELL_OUT,
    SHELL_ERR,
    ERROR
}

@Immutable
data class ConsoleEntry(
    val id: String,
    val role: EntryRole,
    val title: String,
    val text: String,
    val timestampMillis: Long,
    val isStreaming: Boolean = false,
    val exitCode: Int? = null,
    val injectedSkills: List<String> = emptyList()
)

@Immutable
data class StudioSettings(
    val highMotionEnabled: Boolean = true,
    val engineMode: EngineMode = EngineMode.SHELL,
    val isOfflineMode: Boolean = false,
    val apiBaseUrl: String = "http://127.0.0.1:4096",
    val apiModel: String = "opencode-default",
    val apiKey: String = "",
    val offlineBaseUrl: String = "http://127.0.0.1:11434/v1",
    val offlineModelName: String = "qwen2.5-coder:3b",
    val offlineModelFileName: String = "",
    val routerDashboardUrl: String = "http://127.0.0.1:20128",
    val systemPrefix: String = "You are OpenCode Pocket Studio assistant. Be concise, accurate, and output runnable code blocks."
)

sealed interface StoreUiState {
    data object Loading : StoreUiState
    data class Success(val repos: List<RemoteSkillRepo>, val fetchedAtMillis: Long) : StoreUiState
    data class Error(val message: String) : StoreUiState
}
