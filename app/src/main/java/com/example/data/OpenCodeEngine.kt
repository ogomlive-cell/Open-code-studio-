package com.example.data

import com.example.model.LocalSkill
import com.example.model.StudioSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

sealed interface ShellEvent {
    data class Output(val line: String, val isError: Boolean = false) : ShellEvent
    data class Completed(val exitCode: Int) : ShellEvent
}

class OpenCodeEngine(private val workingDir: File) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeProcess: Process? = null

    @Volatile
    private var openCodeSessionId: String? = null

    fun isTermuxAvailable(): Boolean {
        return File("/data/data/com.termux/files/usr/bin").exists()
    }

    fun resetOpenCodeSession() {
        openCodeSessionId = null
    }

    fun stopActiveShell() {
        runCatching { activeProcess?.destroy() }
        activeProcess = null
    }

    /**
     * Executes a real shell command inside app filesDir (or Termux PATH when present)
     * and streams stdout/stderr lines asynchronously.
     */
    fun runShellCommand(command: String): Flow<ShellEvent> = flow {
        val termuxBin = "/data/data/com.termux/files/usr/bin"
        val envPrefix = if (File(termuxBin).exists()) {
            "export PATH=$termuxBin:\$PATH; "
        } else {
            ""
        }
        val process = ProcessBuilder("sh", "-c", "$envPrefix$command")
            .directory(workingDir)
            .redirectErrorStream(false)
            .start()
        activeProcess = process

        try {
            val stdOut = BufferedReader(InputStreamReader(process.inputStream))
            val stdErr = BufferedReader(InputStreamReader(process.errorStream))

            var line = stdOut.readLine()
            while (line != null) {
                currentCoroutineContext().ensureActive()
                emit(ShellEvent.Output(line, isError = false))
                line = stdOut.readLine()
            }

            var errLine = stdErr.readLine()
            while (errLine != null) {
                currentCoroutineContext().ensureActive()
                emit(ShellEvent.Output(errLine, isError = true))
                errLine = stdErr.readLine()
            }

            val exit = process.waitFor()
            emit(ShellEvent.Completed(exit))
        } finally {
            runCatching { process.destroy() }
            if (activeProcess === process) {
                activeProcess = null
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Sends a prompt with injected active skills to a custom OpenCode / OpenAI-compatible
     * HTTP endpoint supporting Server-Sent Events (SSE) token streaming or standard JSON responses.
     */
    fun streamAgentResponse(
        prompt: String,
        activeSkills: List<LocalSkill>,
        settings: StudioSettings
    ): Flow<String> = flow {
        val rawBase = if (settings.isOfflineMode) settings.offlineBaseUrl else settings.apiBaseUrl
        val targetModel = if (settings.isOfflineMode) {
            settings.offlineModelName.ifBlank { "local-model" }
        } else {
            settings.apiModel.ifBlank { "opencode-default" }
        }
        val base = rawBase.trim().trimEnd('/')
        require(base.startsWith("http://") || base.startsWith("https://")) {
            "Endpoint URL must start with http:// or https://"
        }

        val systemContext = buildString {
            append(settings.systemPrefix.trim())
            if (activeSkills.isNotEmpty()) {
                append("\n\n=== ACTIVE OPENCODE SKILLS ===\n")
                activeSkills.forEach { skill ->
                    append("\n[Skill: ${skill.title} (${skill.fileName})]\n")
                    append(skill.content.trim().take(4_000))
                    append("\n")
                }
            }
        }

        // Direct native OpenCode server mode (no API key required)
        if (!settings.isOfflineMode && isNativeOpenCodeEndpoint(base)) {
            val rootUrl = base.removeSuffix("/v1").trimEnd('/')
            val nativeReply = runCatching {
                sendOpenCodeNativeMessage(
                    rootUrl = rootUrl,
                    prompt = prompt,
                    systemContext = systemContext
                )
            }
            if (nativeReply.isSuccess) {
                val replyText = nativeReply.getOrThrow()
                if (replyText.isNotEmpty()) emit(replyText)
                return@flow
            }
            // If server doesn't speak native OpenCode session API, fall back to OpenAI-compatible path below
            val err = nativeReply.exceptionOrNull()
            if (err !is IOException || err.message?.contains("HTTP 404") != true) {
                throw err ?: IOException("Could not reach local OpenCode server at $rootUrl")
            }
        }

        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemContext))
            put(JSONObject().put("role", "user").put("content", prompt))
        }

        val payload = JSONObject().apply {
            put("model", targetModel)
            put("stream", true)
            put("messages", messages)
        }

        val requestBuilder = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream, application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))

        if (!settings.isOfflineMode && !isNativeOpenCodeEndpoint(base) && settings.apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${settings.apiKey.trim()}")
        }

        val response = httpClient.newCall(requestBuilder.build()).execute()
        response.use { res ->
            if (!res.isSuccessful) {
                val errBody = res.body?.string()?.take(300).orEmpty()
                throw IOException("HTTP ${res.code} from $url${if (errBody.isNotBlank()) ": $errBody" else ""}")
            }
            val contentType = res.header("Content-Type").orEmpty().lowercase()
            val body = res.body ?: throw IOException("Empty response body from endpoint.")

            if (contentType.contains("event-stream")) {
                val reader = BufferedReader(InputStreamReader(body.byteStream()))
                var rawLine = reader.readLine()
                while (rawLine != null) {
                    currentCoroutineContext().ensureActive()
                    val line = rawLine.trim()
                    if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isNotEmpty()) {
                            extractDeltaToken(data)?.let { token ->
                                emit(token)
                            }
                        }
                    }
                    rawLine = reader.readLine()
                }
            } else {
                val full = body.string()
                val text = extractStandardResponse(full)
                if (text.isNotEmpty()) emit(text)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun isNativeOpenCodeEndpoint(baseUrl: String): Boolean {
        val lower = baseUrl.lowercase()
        return lower.contains("127.0.0.1:4096") ||
            lower.contains("localhost:4096") ||
            lower.contains("10.0.2.2:4096")
    }

    private fun sendOpenCodeNativeMessage(
        rootUrl: String,
        prompt: String,
        systemContext: String
    ): String {
        val jsonType = "application/json".toMediaType()
        val sessionId = openCodeSessionId ?: run {
            val createBody = JSONObject()
                .put("title", "OpenCode Studio")
                .toString()
                .toRequestBody(jsonType)
            val createReq = Request.Builder()
                .url("$rootUrl/session")
                .header("Accept", "application/json")
                .post(createBody)
                .build()
            httpClient.newCall(createReq).execute().use { res ->
                if (!res.isSuccessful) {
                    val errBody = res.body?.string()?.take(200).orEmpty()
                    throw IOException("HTTP ${res.code} creating OpenCode session${if (errBody.isNotBlank()) ": $errBody" else ""}")
                }
                val obj = JSONObject(res.body?.string().orEmpty())
                val id = obj.optString("id")
                if (id.isBlank()) throw IOException("OpenCode server returned empty session id.")
                openCodeSessionId = id
                id
            }
        }

        val parts = JSONArray().put(
            JSONObject()
                .put("type", "text")
                .put("text", prompt)
        )
        val msgPayload = JSONObject().apply {
            if (systemContext.isNotBlank()) put("system", systemContext)
            put("parts", parts)
        }
        val msgReq = Request.Builder()
            .url("$rootUrl/session/$sessionId/message")
            .header("Accept", "application/json")
            .post(msgPayload.toString().toRequestBody(jsonType))
            .build()

        httpClient.newCall(msgReq).execute().use { res ->
            if (res.code == 404) {
                openCodeSessionId = null
            }
            if (!res.isSuccessful) {
                val errBody = res.body?.string()?.take(240).orEmpty()
                throw IOException("HTTP ${res.code} from OpenCode session${if (errBody.isNotBlank()) ": $errBody" else ""}")
            }
            val raw = res.body?.string().orEmpty()
            return extractOpenCodeNativeParts(raw)
        }
    }

    private fun extractOpenCodeNativeParts(json: String): String {
        return runCatching {
            val obj = JSONObject(json)
            val parts = obj.optJSONArray("parts")
            if (parts != null && parts.length() > 0) {
                val out = buildString {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        val type = part.optString("type")
                        if (type == "text" || part.has("text")) {
                            val text = part.optString("text")
                            if (text.isNotBlank()) {
                                if (isNotEmpty()) append("\n\n")
                                append(text)
                            }
                        }
                    }
                }
                if (out.isNotBlank()) return out
            }
            extractStandardResponse(json)
        }.getOrDefault(json)
    }

    suspend fun pingEndpoint(baseUrl: String, apiKey: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = baseUrl.trim().trimEnd('/')
                require(clean.startsWith("http://") || clean.startsWith("https://")) {
                    "URL must begin with http:// or https://"
                }

                // For local OpenCode server, check native /global/health first (no API key required)
                if (isNativeOpenCodeEndpoint(clean)) {
                    val root = clean.removeSuffix("/v1").trimEnd('/')
                    val healthReq = Request.Builder().url("$root/global/health").get().build()
                    val healthResult = runCatching {
                        httpClient.newCall(healthReq).execute().use { res ->
                            if (res.isSuccessful) {
                                val body = res.body?.string().orEmpty()
                                val ver = runCatching { JSONObject(body).optString("version") }.getOrDefault("")
                                if (ver.isNotBlank()) "OpenCode Live (no API key) • v$ver"
                                else "OpenCode Live (no API key needed)"
                            } else {
                                null
                            }
                        }
                    }.getOrNull()
                    if (healthResult != null) return@runCatching healthResult
                }

                val modelsUrl = if (clean.endsWith("/chat/completions")) {
                    clean.removeSuffix("/chat/completions") + "/models"
                } else {
                    "$clean/models"
                }
                val reqBuilder = Request.Builder().url(modelsUrl).get()
                if (apiKey.isNotBlank() && !isNativeOpenCodeEndpoint(clean)) {
                    reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
                httpClient.newCall(reqBuilder.build()).execute().use { res ->
                    if (res.isSuccessful) {
                        "Connected (HTTP ${res.code})"
                    } else {
                        "Reachable (HTTP ${res.code})"
                    }
                }
            }
        }

    private fun extractDeltaToken(json: String): String? {
        return runCatching {
            val obj = JSONObject(json)
            val choices = obj.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val first = choices.getJSONObject(0)
            val delta = first.optJSONObject("delta")
            when {
                delta != null && delta.has("content") -> delta.optString("content")
                first.has("text") -> first.optString("text")
                else -> null
            }?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun extractStandardResponse(json: String): String {
        return runCatching {
            val obj = JSONObject(json)
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val msg = choices.getJSONObject(0).optJSONObject("message")
                if (msg != null) return msg.optString("content")
                return choices.getJSONObject(0).optString("text")
            }
            obj.optString("response").ifBlank { obj.optString("content").ifBlank { json } }
        }.getOrDefault(json)
    }
}
