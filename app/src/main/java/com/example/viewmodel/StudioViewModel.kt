package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FetchedSkillFile
import com.example.data.GitHubSkillRepository
import com.example.data.OpenCodeEngine
import com.example.data.ShellEvent
import com.example.data.SkillManager
import com.example.data.StudioPreferences
import com.example.data.VoiceNarrator
import com.example.model.AgentPhase
import com.example.model.ConsoleEntry
import com.example.model.EngineMode
import com.example.model.EntryRole
import com.example.model.InstallState
import com.example.model.LocalSkill
import com.example.model.RemoteSkillRepo
import com.example.model.SkillFormat
import com.example.model.StoreCategory
import com.example.model.StoreUiState
import com.example.model.StudioSettings
import com.example.model.StudioTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = StudioPreferences(application)
    private val skillManager = SkillManager(application)
    private val gitHubRepo = GitHubSkillRepository()
    private val engine = OpenCodeEngine(application.filesDir)
    private val narrator = VoiceNarrator(application)

    val isSpeaking: StateFlow<Boolean> = narrator.isSpeaking
    val spokenCaption: StateFlow<String?> = narrator.currentCaption

    private val _voiceEnabled = MutableStateFlow(true)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val _isAutopilotActive = MutableStateFlow(false)
    val isAutopilotActive: StateFlow<Boolean> = _isAutopilotActive.asStateFlow()

    val settings: StateFlow<StudioSettings> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioSettings()
    )

    private val _selectedTab = MutableStateFlow(StudioTab.WORKSPACE)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _localSkills = MutableStateFlow<List<LocalSkill>>(emptyList())
    val localSkills: StateFlow<List<LocalSkill>> = _localSkills.asStateFlow()

    val activeSkills: StateFlow<List<LocalSkill>> = _localSkills
        .combine(preferences.activeSkillIds) { skills, activeIds ->
            skills.filter { activeIds.contains(it.id) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _agentPhase = MutableStateFlow(AgentPhase.IDLE)
    val agentPhase: StateFlow<AgentPhase> = _agentPhase.asStateFlow()

    private val _consoleEntries = MutableStateFlow<List<ConsoleEntry>>(emptyList())
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(StoreCategory.ALL)
    val selectedCategory: StateFlow<StoreCategory> = _selectedCategory.asStateFlow()

    private val _storeState = MutableStateFlow<StoreUiState>(StoreUiState.Loading)
    val storeState: StateFlow<StoreUiState> = _storeState.asStateFlow()

    private val _installStates = MutableStateFlow<Map<Long, InstallState>>(emptyMap())
    val installStates: StateFlow<Map<Long, InstallState>> = _installStates.asStateFlow()

    private val _previewRepo = MutableStateFlow<RemoteSkillRepo?>(null)
    val previewRepo: StateFlow<RemoteSkillRepo?> = _previewRepo.asStateFlow()

    private val _previewFile = MutableStateFlow<FetchedSkillFile?>(null)
    val previewFile: StateFlow<FetchedSkillFile?> = _previewFile.asStateFlow()

    private val _isLoadingPreview = MutableStateFlow(false)
    val isLoadingPreview: StateFlow<Boolean> = _isLoadingPreview.asStateFlow()

    private val _previewError = MutableStateFlow<String?>(null)
    val previewError: StateFlow<String?> = _previewError.asStateFlow()

    private val _pingStatus = MutableStateFlow<String?>(null)
    val pingStatus: StateFlow<String?> = _pingStatus.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    private val _termuxDetected = MutableStateFlow(engine.isTermuxAvailable())
    val termuxDetected: StateFlow<Boolean> = _termuxDetected.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private var activeRunJob: Job? = null
    private var searchJob: Job? = null
    private var storeLoadedOnce = false

    val skillsDirectoryPath: String
        get() = skillManager.skillsDir.absolutePath

    init {
        viewModelScope.launch {
            val seeded = preferences.startersSeeded.first()
            val newlyActive = skillManager.ensureStarterSkills(seeded)
            if (!seeded) {
                preferences.markStartersSeeded(newlyActive)
            }
            refreshLocalSkills()
            seedInitialConsoleBanner()
        }
        viewModelScope.launch {
            preferences.activeSkillIds.collect { ids ->
                _localSkills.update { list ->
                    list.map { skill -> skill.copy(isActive = ids.contains(skill.id)) }
                        .sortedWith(
                            compareByDescending<LocalSkill> { it.isActive }
                                .thenByDescending { it.updatedAtMillis }
                        )
                }
            }
        }
    }

    private fun seedInitialConsoleBanner() {
        val termux = engine.isTermuxAvailable()
        val envLine = if (termux) {
            "Termux toolchain detected at /data/data/com.termux/files/usr/bin"
        } else {
            "Running in Android sandbox shell (/system/bin/sh). Configure Agent API in Settings for OpenCode SSE streaming."
        }
        _consoleEntries.value = listOf(
            ConsoleEntry(
                id = UUID.randomUUID().toString(),
                role = EntryRole.SYSTEM,
                title = "OPENCODE POCKET STUDIO",
                text = "$envLine\nSkills directory: ${skillManager.skillsDir.absolutePath}\nTap any active skill chip below to inject its context into your prompt.",
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
        if (tab == StudioTab.STORE && !storeLoadedOnce) {
            loadStoreSkills(immediate = true)
        }
        val label = when (tab) {
            StudioTab.WORKSPACE -> "Console"
            StudioTab.SKILLS -> "Installed skills"
            StudioTab.STORE -> "GitHub skills store"
        }
        speakIfAllowed("Opening $label.", flush = true)
    }

    fun showMessage(message: String) {
        _snackbarEvents.tryEmit(message)
        speakIfAllowed(message, flush = true)
    }

    fun speak(message: String) {
        speakIfAllowed(message, flush = true)
    }

    fun toggleOfflineMode() {
        viewModelScope.launch {
            val nextOffline = !settings.value.isOfflineMode
            preferences.setOfflineMode(nextOffline)
            val phrase = if (nextOffline) {
                "Switching into offline mode."
            } else {
                "Switching into online mode."
            }
            appendSystemNote(
                title = if (nextOffline) "OFFLINE LOCAL AI MODE" else "ONLINE MODE",
                text = if (nextOffline) {
                    "$phrase\nUsing local model: ${settings.value.offlineModelName}\nEndpoint: ${settings.value.offlineBaseUrl}"
                } else {
                    "$phrase\nUsing endpoint: ${settings.value.apiBaseUrl}"
                }
            )
            narrator.speak(phrase, flush = true)
            _snackbarEvents.tryEmit(phrase)
        }
    }

    fun saveOfflineModelConfig(baseUrl: String, modelName: String, modelFileName: String) {
        viewModelScope.launch {
            preferences.updateOfflineModelConfig(baseUrl, modelName, modelFileName)
            preferences.setOfflineMode(true)
            val spoken = "Offline model ${modelName.ifBlank { "local model" }} saved and ready."
            appendSystemNote(
                title = "OFFLINE MODEL UPDATED",
                text = "Model: $modelName${if (modelFileName.isNotBlank()) " ($modelFileName)" else ""}\nLocal URL: $baseUrl"
            )
            _pingStatus.value = null
            narrator.speak(spoken, flush = true)
            _snackbarEvents.tryEmit(spoken)
        }
    }

    fun applyRouterApiKey(baseUrl: String, dashboardUrl: String, apiKey: String, model: String) {
        viewModelScope.launch {
            preferences.applyRouterApiKey(baseUrl, dashboardUrl, apiKey, model)
            appendSystemNote(
                title = "9ROUTER CONNECTED",
                text = "Endpoint: $baseUrl\nModel: $model\nSwitched into online mode."
            )
            _pingStatus.value = null
            narrator.speak("9Router API key saved. Switching into online mode.", flush = true)
            _snackbarEvents.tryEmit("9Router API key saved")
        }
    }

    fun connectOpenCodeServer() {
        viewModelScope.launch {
            engine.resetOpenCodeSession()
            val directUrl = "http://127.0.0.1:4096"
            preferences.updateEndpointSettings(
                mode = EngineMode.API,
                baseUrl = directUrl,
                model = settings.value.apiModel.ifBlank { "opencode-default" },
                apiKey = "",
                systemPrefix = settings.value.systemPrefix
            )
            preferences.setOfflineMode(false)
            _isPinging.value = true
            _pingStatus.value = null
            val health = engine.pingEndpoint(directUrl, "")
            _isPinging.value = false
            val statusText = health.fold(
                onSuccess = { "✓ $it" },
                onFailure = { "✕ Server not started yet — run: opencode serve --port 4096" }
            )
            _pingStatus.value = statusText
            val isLive = health.isSuccess
            appendSystemNote(
                title = if (isLive) "OPENCODE DIRECT READY" else "OPENCODE DIRECT MODE",
                text = buildString {
                    append("Endpoint: $directUrl\n")
                    append("API Key: None required (direct local session API)\n")
                    append(
                        if (isLive) "Status: Connected & ready to send prompts."
                        else "Status: Start 'opencode serve --port 4096' in Termux, then send any prompt directly."
                    )
                }
            )
            val spoken = if (isLive) {
                "OpenCode connected directly. No API key needed."
            } else {
                "OpenCode direct mode active. No API key needed. Please start opencode serve in Termux."
            }
            narrator.speak(spoken, flush = true)
            _snackbarEvents.tryEmit(
                if (isLive) "OpenCode ready (no API key)" else "Direct mode set — start opencode serve"
            )
        }
    }

    fun toggleVoiceNarration() {
        val next = !_voiceEnabled.value
        _voiceEnabled.value = next
        if (next) {
            narrator.speak("Voice narration enabled.", flush = true)
            _snackbarEvents.tryEmit("Voice narration enabled")
        } else {
            narrator.stop()
            _snackbarEvents.tryEmit("Voice narration muted")
        }
    }

    fun toggleAutopilot() {
        if (_isAutopilotActive.value) {
            stopExecution()
            _isAutopilotActive.value = false
            appendSystemNote(
                title = "AUTOPILOT DISABLED",
                text = VoiceNarrator.PHRASE_AUTOPILOT_DONE
            )
            narrator.speak(VoiceNarrator.PHRASE_AUTOPILOT_DONE, flush = true)
            _snackbarEvents.tryEmit("Autopilot disabled")
        } else {
            _isAutopilotActive.value = true
            appendSystemNote(
                title = "AUTOPILOT ACTIVATED",
                text = "Zero-question autonomous voice mode engaged. Every command, response, and file created will be spoken aloud, then autopilot will auto-disable when done."
            )
            narrator.speak(VoiceNarrator.PHRASE_AUTOPILOT_ON, flush = true)
            _snackbarEvents.tryEmit("Activating autopilot…")

            // If user already typed a task/command, execute it immediately without asking!
            val queued = _promptInput.value.trim()
            if (queued.isNotEmpty()) {
                submitInput()
            }
        }
    }

    fun runAutopilotMission(title: String, command: String) {
        if (!_isAutopilotActive.value) {
            _isAutopilotActive.value = true
            narrator.speak(VoiceNarrator.PHRASE_AUTOPILOT_ON, flush = true)
        }
        speakIfAllowed("Starting mission: $title.", flush = false)
        runQuickShellCommand(command)
    }

    private fun appendSystemNote(title: String, text: String) {
        _consoleEntries.update {
            it + ConsoleEntry(
                id = UUID.randomUUID().toString(),
                role = EntryRole.SYSTEM,
                title = title,
                text = text,
                timestampMillis = System.currentTimeMillis()
            )
        }
    }

    private fun speakIfAllowed(text: String, flush: Boolean = false) {
        if (_voiceEnabled.value || _isAutopilotActive.value) {
            narrator.speak(text, flush = flush)
        }
    }

    private fun finishAutopilotIfArmed(summary: String) {
        if (_isAutopilotActive.value) {
            appendSystemNote(
                title = "AUTOPILOT COMPLETE",
                text = "$summary\n${VoiceNarrator.PHRASE_AUTOPILOT_DONE}"
            )
            narrator.speak(
                "$summary. ${VoiceNarrator.PHRASE_AUTOPILOT_DONE}",
                flush = false
            )
            _isAutopilotActive.value = false
            _snackbarEvents.tryEmit("Work is complete — Autopilot disabled")
        }
    }

    fun toggleHighMotion() {
        viewModelScope.launch {
            val next = !settings.value.highMotionEnabled
            preferences.setHighMotion(next)
            _snackbarEvents.tryEmit(
                if (next) "120Hz High-Motion physics enabled" else "Battery Saver motion mode enabled"
            )
            speakIfAllowed(if (next) "High motion mode enabled." else "Battery saver motion mode enabled.", flush = true)
        }
    }

    fun switchEngineMode(mode: EngineMode) {
        viewModelScope.launch {
            preferences.setEngineMode(mode)
            _snackbarEvents.tryEmit(
                if (mode == EngineMode.SHELL) "Switched to Local Shell mode"
                else "Switched to Agent API streaming mode"
            )
            speakIfAllowed(
                if (mode == EngineMode.SHELL) "Switched to local shell." else "Switched to agent API mode.",
                flush = true
            )
        }
    }

    fun updateEndpointSettings(
        mode: EngineMode,
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrefix: String
    ) {
        viewModelScope.launch {
            preferences.updateEndpointSettings(mode, baseUrl, model, apiKey, systemPrefix)
            _pingStatus.value = null
            _snackbarEvents.tryEmit("Studio configuration saved")
        }
    }

    fun testEndpointConnection(baseUrl: String, apiKey: String) {
        viewModelScope.launch {
            _isPinging.value = true
            _pingStatus.value = null
            val result = engine.pingEndpoint(baseUrl, apiKey)
            _isPinging.value = false
            _pingStatus.value = result.fold(
                onSuccess = { "✓ $it" },
                onFailure = { "✕ ${it.localizedMessage ?: "Connection failed"}" }
            )
        }
    }

    fun updatePromptInput(value: String) {
        _promptInput.value = value
    }

    fun injectSkillIntoPrompt(skill: LocalSkill) {
        val marker = "@${skill.fileName.substringBeforeLast('.')}"
        val current = _promptInput.value
        _promptInput.value = if (current.contains(marker)) {
            current
        } else {
            val sep = if (current.isBlank() || current.endsWith(" ")) "" else " "
            "$current$sep$marker "
        }
        _snackbarEvents.tryEmit("Injected context: ${skill.title}")
        speakIfAllowed("Injected skill ${skill.title}.", flush = true)
    }

    fun clearConsole() {
        stopExecution()
        seedInitialConsoleBanner()
        _snackbarEvents.tryEmit("Console cleared")
        speakIfAllowed("Console cleared.", flush = true)
    }

    fun buildExportTranscript(): String {
        return _consoleEntries.value.joinToString("\n\n") { entry ->
            "[${entry.role.name}] ${entry.title}\n${entry.text}"
        }
    }

    fun submitInput() {
        val raw = _promptInput.value.trim()
        if (raw.isEmpty()) return
        _promptInput.value = ""
        val currentSettings = settings.value
        val active = activeSkills.value

        activeRunJob?.cancel()
        if (currentSettings.engineMode == EngineMode.SHELL) {
            runShell(raw)
        } else {
            runAgentPrompt(raw, active, currentSettings)
        }
    }

    fun runQuickShellCommand(command: String) {
        activeRunJob?.cancel()
        viewModelScope.launch {
            if (settings.value.engineMode != EngineMode.SHELL) {
                preferences.setEngineMode(EngineMode.SHELL)
            }
            runShell(command)
        }
    }

    private fun runShell(command: String) {
        val userEntry = ConsoleEntry(
            id = UUID.randomUUID().toString(),
            role = EntryRole.USER,
            title = "sh $",
            text = command,
            timestampMillis = System.currentTimeMillis()
        )
        val outId = UUID.randomUUID().toString()
        val outputEntry = ConsoleEntry(
            id = outId,
            role = EntryRole.SHELL_OUT,
            title = "stdout",
            text = "",
            timestampMillis = System.currentTimeMillis(),
            isStreaming = true
        )
        _consoleEntries.update { it + userEntry + outputEntry }
        _agentPhase.value = AgentPhase.EXECUTING

        val cmdFiles = VoiceNarrator.extractMentionedFiles(command)
        val startSpeech = if (cmdFiles.isNotEmpty()) {
            "Running command on ${cmdFiles.joinToString(", ")}."
        } else {
            "Executing shell command: ${command.take(70)}."
        }
        speakIfAllowed(startSpeech, flush = !_isAutopilotActive.value)

        activeRunJob = viewModelScope.launch {
            val buffer = StringBuilder()
            val spokenFiles = mutableSetOf<String>()
            engine.runShellCommand(command)
                .catch { err ->
                    val errMsg = err.localizedMessage ?: "Failed to run command."
                    _consoleEntries.update { list ->
                        list.map {
                            if (it.id == outId) it.copy(
                                role = EntryRole.ERROR,
                                title = "shell error",
                                text = errMsg,
                                isStreaming = false
                            ) else it
                        }
                    }
                    _agentPhase.value = AgentPhase.ERROR
                    speakIfAllowed("Shell error: $errMsg", flush = false)
                    finishAutopilotIfArmed("Task stopped with an error")
                }
                .collect { event ->
                    when (event) {
                        is ShellEvent.Output -> {
                            if (buffer.isNotEmpty()) buffer.append('\n')
                            if (event.isError) buffer.append("[stderr] ")
                            buffer.append(event.line)
                            val snapshot = buffer.toString()
                            _consoleEntries.update { list ->
                                list.map {
                                    if (it.id == outId) it.copy(text = snapshot) else it
                                }
                            }
                            // Narrate newly spotted files/folders in real time
                            val newFiles = VoiceNarrator.extractMentionedFiles(event.line)
                                .filter { spokenFiles.add(it) }
                            if (newFiles.isNotEmpty() && spokenFiles.size <= 8) {
                                speakIfAllowed("Working with ${newFiles.joinToString(", ")}.", flush = false)
                            }
                        }

                        is ShellEvent.Completed -> {
                            val finalText = buffer.toString().ifBlank { "(no output)" }
                            _consoleEntries.update { list ->
                                list.map {
                                    if (it.id == outId) it.copy(
                                        text = finalText,
                                        isStreaming = false,
                                        exitCode = event.exitCode,
                                        role = if (event.exitCode == 0) EntryRole.SHELL_OUT else EntryRole.SHELL_ERR
                                    ) else it
                                }
                            }
                            _agentPhase.value = if (event.exitCode == 0) AgentPhase.IDLE else AgentPhase.ERROR
                            val doneSummary = if (event.exitCode == 0) {
                                if (spokenFiles.isNotEmpty()) {
                                    "Command finished with files ${spokenFiles.take(4).joinToString(", ")}"
                                } else {
                                    "Command finished cleanly"
                                }
                            } else {
                                "Command exited with code ${event.exitCode}"
                            }
                            if (_isAutopilotActive.value) {
                                finishAutopilotIfArmed(doneSummary)
                            } else {
                                speakIfAllowed("$doneSummary.", flush = false)
                            }
                        }
                    }
                }
        }
    }

    private fun runAgentPrompt(
        prompt: String,
        active: List<LocalSkill>,
        currentSettings: StudioSettings
    ) {
        val injectedTitles = active.map { it.title }
        val userEntry = ConsoleEntry(
            id = UUID.randomUUID().toString(),
            role = EntryRole.USER,
            title = "prompt",
            text = prompt,
            timestampMillis = System.currentTimeMillis(),
            injectedSkills = injectedTitles
        )
        val agentId = UUID.randomUUID().toString()
        val agentEntry = ConsoleEntry(
            id = agentId,
            role = EntryRole.AGENT,
            title = if (currentSettings.isOfflineMode) {
                "${currentSettings.offlineModelName} (Offline)"
            } else {
                currentSettings.apiModel.ifBlank { "OpenCode Agent" }
            },
            text = "",
            timestampMillis = System.currentTimeMillis(),
            isStreaming = true,
            injectedSkills = injectedTitles
        )
        _consoleEntries.update { it + userEntry + agentEntry }
        _agentPhase.value = AgentPhase.THINKING

        val skillPhrase = if (active.isNotEmpty()) {
            " with ${active.size} active skill${if (active.size == 1) "" else "s"}"
        } else ""
        speakIfAllowed("Sending prompt to OpenCode agent$skillPhrase.", flush = !_isAutopilotActive.value)

        activeRunJob = viewModelScope.launch {
            val acc = StringBuilder()
            engine.streamAgentResponse(prompt, active, currentSettings)
                .catch { err ->
                    val detail = err.localizedMessage ?: "Could not connect to endpoint."
                    val targetUrl = if (currentSettings.isOfflineMode) {
                        currentSettings.offlineBaseUrl
                    } else {
                        currentSettings.apiBaseUrl
                    }
                    val hint = if (targetUrl.contains(":4096")) {
                        "No API key is needed for local OpenCode. Run 'opencode serve --port 4096' in Termux and retry."
                    } else {
                        "Verify your local server is running, or tap Settings to update URL / switch to Local Shell."
                    }
                    _consoleEntries.update { list ->
                        list.map {
                            if (it.id == agentId) it.copy(
                                role = EntryRole.ERROR,
                                title = "Endpoint Unreachable",
                                text = "$detail\n\nEndpoint: $targetUrl\n$hint",
                                isStreaming = false
                            ) else it
                        }
                    }
                    _agentPhase.value = AgentPhase.ERROR
                    speakIfAllowed(
                        if (targetUrl.contains(":4096")) {
                            "Local OpenCode server is not running. Start opencode serve in Termux."
                        } else {
                            "Endpoint unreachable. Please check your local server URL."
                        },
                        flush = false
                    )
                    finishAutopilotIfArmed("Agent endpoint could not be reached")
                }
                .collect { chunk ->
                    _agentPhase.value = AgentPhase.STREAMING
                    acc.append(chunk)
                    val text = acc.toString()
                    _consoleEntries.update { list ->
                        list.map {
                            if (it.id == agentId) it.copy(text = text) else it
                        }
                    }
                }

            if (_agentPhase.value != AgentPhase.ERROR) {
                val final = acc.toString()
                _consoleEntries.update { list ->
                    list.map {
                        if (it.id == agentId) it.copy(
                            text = final.ifBlank { "(empty response)" },
                            isStreaming = false
                        ) else it
                    }
                }
                _agentPhase.value = AgentPhase.IDLE
                val files = VoiceNarrator.extractMentionedFiles(final)
                val codeBlocks = Regex("```").findAll(final).count() / 2
                val summary = buildString {
                    append("Agent response ready")
                    if (codeBlocks > 0) append(" with $codeBlocks code block${if (codeBlocks == 1) "" else "s"}")
                    if (files.isNotEmpty()) append(". Files mentioned: ${files.take(4).joinToString(", ")}")
                }
                if (_isAutopilotActive.value) {
                    finishAutopilotIfArmed(summary)
                } else {
                    speakIfAllowed(summary, flush = false)
                }
            }
        }
    }

    fun stopExecution() {
        activeRunJob?.cancel()
        activeRunJob = null
        engine.stopActiveShell()
        _consoleEntries.update { list ->
            list.map { if (it.isStreaming) it.copy(isStreaming = false) else it }
        }
        if (_agentPhase.value != AgentPhase.IDLE) {
            _agentPhase.value = AgentPhase.IDLE
        }
    }

    // ---- Local Skills ----

    fun refreshLocalSkills() {
        viewModelScope.launch {
            val activeIds = preferences.activeSkillIds.first()
            _localSkills.value = skillManager.listLocalSkills(activeIds)
            syncInstalledStates()
        }
    }

    fun toggleSkillActive(skill: LocalSkill, active: Boolean) {
        viewModelScope.launch {
            preferences.setSkillActive(skill.id, active)
            val msg = if (active) "${skill.title} activated for session"
            else "${skill.title} deactivated"
            _snackbarEvents.tryEmit(msg)
            speakIfAllowed(msg, flush = true)
        }
    }

    fun createCustomSkill(
        title: String,
        author: String,
        category: String,
        description: String,
        rawContent: String,
        format: SkillFormat,
        activateImmediately: Boolean
    ) {
        viewModelScope.launch {
            runCatching {
                val created = skillManager.saveCustomSkill(
                    title = title,
                    author = author,
                    category = category,
                    description = description,
                    rawContent = rawContent,
                    format = format
                )
                if (activateImmediately) {
                    preferences.setSkillActive(created.id, true)
                }
                refreshLocalSkills()
                _snackbarEvents.tryEmit("Saved ${created.fileName}")
                speakIfAllowed("Created file ${created.fileName}.", flush = false)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save skill")
            }
        }
    }

    fun updateExistingSkill(skill: LocalSkill, newContent: String) {
        viewModelScope.launch {
            runCatching {
                skillManager.updateSkillContent(skill.fileName, newContent)
                refreshLocalSkills()
                _snackbarEvents.tryEmit("Updated ${skill.fileName}")
                speakIfAllowed("Updated file ${skill.fileName}.", flush = false)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update skill")
            }
        }
    }

    fun importSkillFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = skillManager.importFromUri(uri)
            result.fold(
                onSuccess = { imported ->
                    preferences.setSkillActive(imported.id, true)
                    refreshLocalSkills()
                    _snackbarEvents.tryEmit("Imported ${imported.fileName}")
                    speakIfAllowed("Imported skill file ${imported.fileName}.", flush = false)
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "File import failed")
                    speakIfAllowed("File import failed.", flush = false)
                }
            )
        }
    }

    fun deleteSkill(skill: LocalSkill) {
        viewModelScope.launch {
            skillManager.deleteSkill(skill.fileName)
            preferences.removeActiveSkill(skill.id)
            refreshLocalSkills()
            _snackbarEvents.tryEmit("Removed ${skill.fileName}")
            speakIfAllowed("Removed skill ${skill.title}.", flush = false)
        }
    }

    // ---- GitHub Online Store ----

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        loadStoreSkills(immediate = false)
    }

    fun selectCategory(category: StoreCategory) {
        if (_selectedCategory.value == category && storeLoadedOnce) return
        _selectedCategory.value = category
        loadStoreSkills(immediate = true)
    }

    fun loadStoreSkills(immediate: Boolean = true) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!immediate) delay(420)
            storeLoadedOnce = true
            _storeState.value = StoreUiState.Loading
            val result = gitHubRepo.searchSkills(
                query = _searchQuery.value,
                category = _selectedCategory.value
            )
            result.fold(
                onSuccess = { repos ->
                    _storeState.value = StoreUiState.Success(
                        repos = repos,
                        fetchedAtMillis = System.currentTimeMillis()
                    )
                    syncInstalledStates()
                },
                onFailure = { err ->
                    _storeState.value = StoreUiState.Error(
                        err.localizedMessage ?: "Unable to reach GitHub API."
                    )
                }
            )
        }
    }

    fun openRepoPreview(repo: RemoteSkillRepo) {
        _previewRepo.value = repo
        _previewFile.value = null
        _previewError.value = null
        _isLoadingPreview.value = true
        speakIfAllowed("Opening preview for ${repo.name}.", flush = true)
        viewModelScope.launch {
            val result = gitHubRepo.fetchRawSkillFile(repo)
            _isLoadingPreview.value = false
            result.fold(
                onSuccess = { fetched -> _previewFile.value = fetched },
                onFailure = { err ->
                    _previewError.value = err.localizedMessage ?: "Could not load raw skill file."
                }
            )
        }
    }

    fun closeRepoPreview() {
        _previewRepo.value = null
        _previewFile.value = null
        _previewError.value = null
    }

    fun installRemoteSkill(repo: RemoteSkillRepo, prefetched: FetchedSkillFile? = null) {
        val currentState = _installStates.value[repo.id]
        if (currentState == InstallState.DOWNLOADING) return

        viewModelScope.launch {
            _installStates.update { it + (repo.id to InstallState.DOWNLOADING) }
            val fileResult = if (prefetched != null) {
                Result.success(prefetched)
            } else {
                gitHubRepo.fetchRawSkillFile(repo)
            }

            fileResult.fold(
                onSuccess = { fetched ->
                    runCatching {
                        val saved = skillManager.saveRemoteSkill(
                            repo = repo,
                            rawContent = fetched.content,
                            sourceFileName = fetched.fileName
                        )
                        preferences.setSkillActive(saved.id, true)
                        refreshLocalSkills()
                        _installStates.update { it + (repo.id to InstallState.INSTALLED) }
                        _snackbarEvents.tryEmit("Installed ${saved.title} → Tab 2")
                        speakIfAllowed("Installed skill ${saved.title} to file ${saved.fileName}.", flush = false)
                    }.onFailure { err ->
                        _installStates.update { it + (repo.id to InstallState.FAILED) }
                        _snackbarEvents.tryEmit(err.localizedMessage ?: "Save failed")
                    }
                },
                onFailure = { err ->
                    _installStates.update { it + (repo.id to InstallState.FAILED) }
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Download failed")
                }
            )
        }
    }

    private fun syncInstalledStates() {
        val installedSources = _localSkills.value.mapNotNull { it.sourceRepo?.lowercase() }.toSet()
        val repos = (_storeState.value as? StoreUiState.Success)?.repos.orEmpty()
        _installStates.update { current ->
            val mutable = current.toMutableMap()
            repos.forEach { repo ->
                if (installedSources.contains(repo.fullName.lowercase())) {
                    mutable[repo.id] = InstallState.INSTALLED
                } else if (mutable[repo.id] == InstallState.INSTALLED) {
                    mutable[repo.id] = InstallState.IDLE
                }
            }
            mutable
        }
    }

    override fun onCleared() {
        super.onCleared()
        narrator.shutdown()
    }
}
