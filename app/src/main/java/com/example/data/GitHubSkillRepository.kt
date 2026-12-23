package com.example.data

import com.example.model.RemoteSkillRepo
import com.example.model.StoreCategory
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubSearchResponse(
    @Json(name = "total_count") val totalCount: Int = 0,
    val items: List<GitHubRepoDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
    val id: Long,
    val name: String,
    @Json(name = "full_name") val fullName: String,
    val owner: GitHubOwnerDto,
    val description: String? = null,
    @Json(name = "stargazers_count") val stars: Int = 0,
    @Json(name = "forks_count") val forks: Int = 0,
    val language: String? = null,
    @Json(name = "default_branch") val defaultBranch: String = "main",
    @Json(name = "html_url") val htmlUrl: String = "",
    val topics: List<String> = emptyList(),
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubOwnerDto(
    val login: String
)

interface GitHubApiService {
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 24
    ): GitHubSearchResponse
}

data class FetchedSkillFile(
    val fileName: String,
    val content: String,
    val rawUrl: String
)

class GitHubSkillRepository {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "OpenCode-Pocket-Studio-Android")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .build()
            chain.proceed(request)
        }
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApiService::class.java)

    suspend fun searchSkills(
        query: String,
        category: StoreCategory
    ): Result<List<RemoteSkillRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val userQuery = query.trim()
            val finalQuery = when {
                userQuery.isNotEmpty() && category == StoreCategory.ALL ->
                    "$userQuery (skill OR opencode OR prompt OR agent)"
                userQuery.isNotEmpty() ->
                    "$userQuery ${category.querySuffix}"
                else -> category.querySuffix
            }
            val response = api.searchRepositories(query = finalQuery)
            response.items.map { dto ->
                RemoteSkillRepo(
                    id = dto.id,
                    fullName = dto.fullName,
                    name = dto.name,
                    ownerLogin = dto.owner.login,
                    description = dto.description?.trim().orEmpty()
                        .ifEmpty { "Community repository for agent workflows and developer instructions." },
                    stars = dto.stars,
                    forks = dto.forks,
                    language = dto.language,
                    defaultBranch = dto.defaultBranch.ifBlank { "main" },
                    htmlUrl = dto.htmlUrl,
                    topics = dto.topics.take(4),
                    updatedAt = dto.updatedAt.take(10)
                )
            }
        }.recoverCatching { throwable ->
            val msg = when {
                throwable is retrofit2.HttpException && throwable.code() == 403 ->
                    "GitHub API rate limit reached. Try again in a moment."
                throwable is IOException ->
                    "Network unreachable. Check your internet connection."
                else -> throwable.localizedMessage ?: "Failed to query GitHub repositories."
            }
            throw IOException(msg, throwable)
        }
    }

    /**
     * Tries common skill markdown/config entry points directly on raw.githubusercontent.com.
     */
    suspend fun fetchRawSkillFile(repo: RemoteSkillRepo): Result<FetchedSkillFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val branches = listOf(repo.defaultBranch, "main", "master").distinct()
                val candidates = listOf(
                    "SKILL.md",
                    "skill.md",
                    ".opencode/SKILL.md",
                    ".opencode/skill.md",
                    "skills/SKILL.md",
                    "PROMPT.md",
                    "AGENTS.md",
                    "README.md",
                    "readme.md"
                )
                for (branch in branches) {
                    for (path in candidates) {
                        val url = "https://raw.githubusercontent.com/${repo.fullName}/$branch/$path"
                        val request = Request.Builder().url(url).get().build()
                        val response = runCatching { okHttpClient.newCall(request).execute() }.getOrNull()
                        response?.use { res ->
                            if (res.isSuccessful) {
                                val body = res.body?.string().orEmpty()
                                if (body.isNotBlank()) {
                                    return@runCatching FetchedSkillFile(
                                        fileName = path.substringAfterLast('/'),
                                        content = body.take(65_000),
                                        rawUrl = url
                                    )
                                }
                            }
                        }
                    }
                }
                throw IOException("No SKILL.md, AGENTS.md, or README.md found in ${repo.fullName}.")
            }
        }
}
