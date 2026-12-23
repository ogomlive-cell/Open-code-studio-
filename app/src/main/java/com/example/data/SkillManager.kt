package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.LocalSkill
import com.example.model.RemoteSkillRepo
import com.example.model.SkillFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class SkillManager(private val context: Context) {

    val skillsDir: File
        get() = File(context.filesDir, "opencode_skills").apply {
            if (!exists()) mkdirs()
        }

    suspend fun listLocalSkills(activeIds: Set<String>): List<LocalSkill> =
        withContext(Dispatchers.IO) {
            val files = skillsDir.listFiles { file ->
                file.isFile && file.extension.lowercase() in SUPPORTED_EXTENSIONS
            } ?: return@withContext emptyList()

            files.mapNotNull { file ->
                runCatching {
                    val content = file.readText(Charsets.UTF_8)
                    parseSkillFile(file, content, isActive = activeIds.contains(file.name))
                }.getOrNull()
            }.sortedWith(compareByDescending<LocalSkill> { it.isActive }.thenByDescending { it.updatedAtMillis })
        }

    suspend fun ensureStarterSkills(alreadySeeded: Boolean): Set<String> =
        withContext(Dispatchers.IO) {
            if (alreadySeeded) return@withContext emptySet()
            val seededIds = mutableSetOf<String>()
            val existing = skillsDir.listFiles()?.size ?: 0
            if (existing == 0) {
                starterSkills().forEach { (fileName, content) ->
                    val target = resolveSafeFile(fileName)
                    if (!target.exists()) {
                        target.writeText(content, Charsets.UTF_8)
                    }
                }
                seededIds.add("kotlin_compose_architect.md")
            }
            seededIds
        }

    suspend fun saveCustomSkill(
        title: String,
        author: String,
        category: String,
        description: String,
        rawContent: String,
        format: SkillFormat,
        preferredFileName: String? = null
    ): LocalSkill = withContext(Dispatchers.IO) {
        val baseSlug = sanitizeSlug(preferredFileName ?: title.ifBlank { "custom_skill" })
        val fileName = if (baseSlug.endsWith(".${format.extension}", ignoreCase = true)) {
            baseSlug
        } else {
            "${baseSlug.substringBeforeLast('.')}.${format.extension}"
        }
        val finalContent = buildFormattedContent(
            title = title,
            author = author,
            category = category,
            description = description,
            rawContent = rawContent,
            format = format
        )
        val file = resolveSafeFile(fileName)
        file.writeText(finalContent, Charsets.UTF_8)
        parseSkillFile(file, finalContent, isActive = false)
    }

    suspend fun saveRemoteSkill(
        repo: RemoteSkillRepo,
        rawContent: String,
        sourceFileName: String
    ): LocalSkill = withContext(Dispatchers.IO) {
        val ext = sourceFileName.substringAfterLast('.', "md").lowercase()
            .takeIf { it in SUPPORTED_EXTENSIONS } ?: "md"
        val slug = sanitizeSlug("${repo.ownerLogin}_${repo.name}")
        val fileName = "$slug.$ext"
        val wrapped = if (rawContent.trimStart().startsWith("---") || ext != "md") {
            rawContent
        } else {
            buildString {
                appendLine("---")
                appendLine("title: ${repo.name.replace('-', ' ').replace('_', ' ')}")
                appendLine("author: ${repo.ownerLogin}")
                appendLine("category: ${repo.language ?: "GitHub"}")
                appendLine("source: ${repo.fullName}")
                appendLine("stars: ${repo.stars}")
                appendLine("description: ${repo.description.replace('\n', ' ').trim()}")
                appendLine("---")
                appendLine()
                append(rawContent.trim())
                appendLine()
            }
        }
        val file = resolveSafeFile(fileName)
        file.writeText(wrapped, Charsets.UTF_8)
        parseSkillFile(file, wrapped, isActive = false)
    }

    suspend fun importFromUri(uri: Uri): Result<LocalSkill> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "imported_skill.md"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val candidate = cursor.getString(idx)
                        if (!candidate.isNullOrBlank()) displayName = candidate
                    }
                }
            }
            val rawText = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to read selected file.")

            require(rawText.isNotBlank()) { "Selected file is empty." }
            val ext = displayName.substringAfterLast('.', "md").lowercase()
                .takeIf { it in SUPPORTED_EXTENSIONS } ?: "md"
            val baseName = sanitizeSlug(displayName.substringBeforeLast('.'))
            val target = resolveSafeFile("$baseName.$ext")
            target.writeText(rawText, Charsets.UTF_8)
            parseSkillFile(target, rawText, isActive = false)
        }
    }

    suspend fun updateSkillContent(fileName: String, newContent: String): LocalSkill =
        withContext(Dispatchers.IO) {
            val file = resolveSafeFile(fileName)
            file.writeText(newContent, Charsets.UTF_8)
            parseSkillFile(file, newContent, isActive = false)
        }

    suspend fun deleteSkill(fileName: String): Boolean = withContext(Dispatchers.IO) {
        val file = resolveSafeFile(fileName)
        if (file.exists()) file.delete() else false
    }

    private fun resolveSafeFile(fileName: String): File {
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").trimStart('.')
        require(cleanName.isNotBlank()) { "Invalid filename." }
        val rootCanonical = skillsDir.canonicalPath
        val target = File(skillsDir, cleanName)
        require(target.canonicalPath.startsWith(rootCanonical + File.separator)) {
            "Unsafe file path detected."
        }
        return target
    }

    private fun sanitizeSlug(raw: String): String {
        val slug = raw.lowercase()
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_', '.', '-')
            .take(48)
        return slug.ifEmpty { "skill_${System.currentTimeMillis() % 10000}" }
    }

    private fun buildFormattedContent(
        title: String,
        author: String,
        category: String,
        description: String,
        rawContent: String,
        format: SkillFormat
    ): String {
        val trimmed = rawContent.trim()
        return when (format) {
            SkillFormat.MARKDOWN -> {
                if (trimmed.startsWith("---")) trimmed else buildString {
                    appendLine("---")
                    appendLine("title: ${title.ifBlank { "Custom Skill" }}")
                    appendLine("author: ${author.ifBlank { "Local User" }}")
                    appendLine("category: ${category.ifBlank { "Custom" }}")
                    if (description.isNotBlank()) appendLine("description: ${description.trim()}")
                    appendLine("---")
                    appendLine()
                    append(trimmed)
                }
            }

            SkillFormat.JSON -> {
                if (trimmed.startsWith("{")) trimmed else JSONObject().apply {
                    put("title", title.ifBlank { "Custom Skill" })
                    put("author", author.ifBlank { "Local User" })
                    put("category", category.ifBlank { "Custom" })
                    put("description", description.ifBlank { "Custom OpenCode skill module." })
                    put("instructions", trimmed)
                }.toString(2)
            }

            SkillFormat.YAML -> {
                if (trimmed.contains("instructions:")) trimmed else buildString {
                    appendLine("title: ${title.ifBlank { "Custom Skill" }}")
                    appendLine("author: ${author.ifBlank { "Local User" }}")
                    appendLine("category: ${category.ifBlank { "Custom" }}")
                    appendLine("description: ${description.ifBlank { "Custom OpenCode skill module." }}")
                    appendLine("instructions: |")
                    trimmed.lines().forEach { appendLine("  $it") }
                }
            }
        }
    }

    private fun parseSkillFile(file: File, content: String, isActive: Boolean): LocalSkill {
        val format = SkillFormat.fromFilename(file.name)
        var title = file.nameWithoutExtension.replace('_', ' ').replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar(Char::titlecase) }
        var author = "Local"
        var category = format.label
        var description = ""
        var sourceRepo: String? = null

        when (format) {
            SkillFormat.MARKDOWN -> {
                val frontmatter = extractFrontmatter(content)
                frontmatter["title"]?.let { if (it.isNotBlank()) title = it }
                frontmatter["name"]?.let { if (it.isNotBlank() && !frontmatter.containsKey("title")) title = it }
                frontmatter["author"]?.let { if (it.isNotBlank()) author = it }
                frontmatter["category"]?.let { if (it.isNotBlank()) category = it }
                frontmatter["description"]?.let { if (it.isNotBlank()) description = it }
                frontmatter["source"]?.let { if (it.isNotBlank()) sourceRepo = it }
                if (description.isBlank()) {
                    val bodyLines = stripFrontmatter(content)
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("```") }
                    description = bodyLines.firstOrNull()?.take(140) ?: "Markdown instruction module."
                }
            }

            SkillFormat.JSON -> {
                runCatching {
                    val obj = JSONObject(content)
                    obj.optString("title").takeIf { it.isNotBlank() }?.let { title = it }
                        ?: obj.optString("name").takeIf { it.isNotBlank() }?.let { title = it }
                    obj.optString("author").takeIf { it.isNotBlank() }?.let { author = it }
                    obj.optString("category").takeIf { it.isNotBlank() }?.let { category = it }
                    obj.optString("description").takeIf { it.isNotBlank() }?.let { description = it }
                    obj.optString("source").takeIf { it.isNotBlank() }?.let { sourceRepo = it }
                    if (description.isBlank()) {
                        description = obj.optString("instructions").take(140)
                            .ifBlank { "JSON agent configuration module." }
                    }
                }
            }

            SkillFormat.YAML -> {
                val meta = parseSimpleYamlHeader(content)
                meta["title"]?.let { if (it.isNotBlank()) title = it }
                meta["name"]?.let { if (it.isNotBlank() && !meta.containsKey("title")) title = it }
                meta["author"]?.let { if (it.isNotBlank()) author = it }
                meta["category"]?.let { if (it.isNotBlank()) category = it }
                meta["description"]?.let { if (it.isNotBlank()) description = it }
                meta["source"]?.let { if (it.isNotBlank()) sourceRepo = it }
                if (description.isBlank()) {
                    description = "YAML workflow ruleset for OpenCode sessions."
                }
            }
        }

        return LocalSkill(
            id = file.name,
            fileName = file.name,
            title = title,
            description = description,
            author = author,
            category = category,
            format = format,
            content = content,
            sizeBytes = file.length(),
            updatedAtMillis = file.lastModified(),
            isActive = isActive,
            sourceRepo = sourceRepo
        )
    }

    private fun extractFrontmatter(content: String): Map<String, String> {
        val trimmed = content.trimStart()
        if (!trimmed.startsWith("---")) return emptyMap()
        val endIdx = trimmed.indexOf("\n---", startIndex = 3)
        if (endIdx < 0) return emptyMap()
        val block = trimmed.substring(3, endIdx)
        return parseSimpleYamlHeader(block)
    }

    private fun stripFrontmatter(content: String): String {
        val trimmed = content.trimStart()
        if (!trimmed.startsWith("---")) return content
        val endIdx = trimmed.indexOf("\n---", startIndex = 3)
        return if (endIdx >= 0) trimmed.substring(endIdx + 4).trim() else content
    }

    private fun parseSimpleYamlHeader(block: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        block.lines().forEach { line ->
            if (!line.startsWith(" ") && !line.startsWith("#") && line.contains(":")) {
                val key = line.substringBefore(":").trim().lowercase()
                val value = line.substringAfter(":").trim().trim('"', '\'')
                if (key.isNotEmpty() && value.isNotEmpty() && value != "|") {
                    map[key] = value
                }
            }
        }
        return map
    }

    private fun starterSkills(): List<Pair<String, String>> = listOf(
        "kotlin_compose_architect.md" to """
            ---
            title: Kotlin Compose Architect
            author: OpenCode Core
            category: Android
            description: Enforces M3 dark UI, unidirectional StateFlow, lifecycle-safe collection, and modular Compose screens.
            ---

            # Kotlin & Jetpack Compose Architecture Rules

            - Use Material 3 components exclusively with semantic `MaterialTheme.colorScheme` tokens.
            - Keep composables stateless where possible; hoist actions and render immutable UI state.
            - Prefer `collectAsStateWithLifecycle()` for Flow state in Android screens.
            - Keep files modular and avoid monolithic screens exceeding 450 lines.
            - Ensure every interactive element meets the 48dp minimum touch target size.
        """.trimIndent(),
        "termux_shell_doctor.yaml" to """
            title: Termux Shell Doctor
            author: OpenCode Core
            category: Termux
            description: Diagnostics and safe POSIX shell command patterns tailored for Android and Termux sandboxes.
            instructions: |
              - Prefer portable POSIX sh flags over GNU-only extensions when running inside Android /system/bin/sh.
              - Check whether Termux binaries exist under /data/data/com.termux/files/usr/bin before invoking pkg/apt/python3.
              - Never run destructive rm -rf commands without showing the resolved target directory first.
              - Output concise single-line pipelines with explicit exit-code checks.
        """.trimIndent(),
        "debug_trace_analyzer.json" to """
            {
              "title": "Stacktrace Root-Cause Analyzer",
              "author": "OpenCode Core",
              "category": "Debugging",
              "description": "Transforms verbose Android, Kotlin, or Python tracebacks into targeted root-cause fixes with minimal diffs.",
              "output_format": ["root_cause", "affected_file", "minimal_patch", "verification_command"],
              "instructions": "Identify the deepest app-level frame first, explain the invariant violation in two sentences, and provide the smallest runnable fix inside a fenced code block."
            }
        """.trimIndent()
    )

    companion object {
        val SUPPORTED_EXTENSIONS = setOf("md", "json", "yaml", "yml")
    }
}
