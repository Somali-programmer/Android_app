package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class SupabaseApiException(val code: Int, override val message: String) : Exception(message)

class SupabaseRestClient {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun testConnection(config: SupabaseConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Enter a valid https:// project URL and anon key." }
            val endpoint = "${config.normalizedUrl}/auth/v1/settings"
            val response = executeRequest(
                method = "GET",
                urlString = endpoint,
                config = config,
                accessToken = null,
                body = null
            )
            if (response.code in 200..299) {
                "Connected (HTTP ${response.code})"
            } else {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun signInWithEmail(
        config: SupabaseConfig,
        email: String,
        password: String
    ): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase is not configured." }
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }.toString()
            val response = executeRequest(
                method = "POST",
                urlString = "${config.normalizedUrl}/auth/v1/token?grant_type=password",
                config = config,
                accessToken = null,
                body = payload
            )
            if (response.code in 200..299) {
                json.decodeFromString<SupabaseAuthSession>(response.body)
            } else {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun signUpWithEmail(
        config: SupabaseConfig,
        fullName: String,
        email: String,
        password: String
    ): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase is not configured." }
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
                put("data", buildJsonObject {
                    put("full_name", fullName.trim())
                })
            }.toString()
            val response = executeRequest(
                method = "POST",
                urlString = "${config.normalizedUrl}/auth/v1/signup",
                config = config,
                accessToken = null,
                body = payload
            )
            if (response.code in 200..299) {
                json.decodeFromString<SupabaseAuthSession>(response.body)
            } else {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun upsertTasks(
        config: SupabaseConfig,
        accessToken: String,
        tasks: List<RemoteTaskDto>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (tasks.isEmpty()) return@runCatching
            require(config.isConfigured) { "Supabase is not configured." }
            val body = json.encodeToString(tasks)
            val response = executeRequest(
                method = "POST",
                urlString = "${config.normalizedUrl}/rest/v1/tasks?on_conflict=user_id,local_id",
                config = config,
                accessToken = accessToken,
                body = body,
                extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
            )
            if (response.code !in 200..299) {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun fetchTasks(
        config: SupabaseConfig,
        accessToken: String,
        userId: String
    ): Result<List<RemoteTaskDto>> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase is not configured." }
            val encodedUid = URLEncoder.encode(userId, "UTF-8")
            val response = executeRequest(
                method = "GET",
                urlString = "${config.normalizedUrl}/rest/v1/tasks?user_id=eq.$encodedUid&select=*",
                config = config,
                accessToken = accessToken,
                body = null
            )
            if (response.code in 200..299) {
                json.decodeFromString<List<RemoteTaskDto>>(response.body)
            } else {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun upsertSubtasks(
        config: SupabaseConfig,
        accessToken: String,
        subtasks: List<RemoteSubtaskDto>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (subtasks.isEmpty()) return@runCatching
            require(config.isConfigured) { "Supabase is not configured." }
            val body = json.encodeToString(subtasks)
            val response = executeRequest(
                method = "POST",
                urlString = "${config.normalizedUrl}/rest/v1/subtasks?on_conflict=user_id,local_id",
                config = config,
                accessToken = accessToken,
                body = body,
                extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
            )
            if (response.code !in 200..299) {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    suspend fun fetchSubtasks(
        config: SupabaseConfig,
        accessToken: String,
        userId: String
    ): Result<List<RemoteSubtaskDto>> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Supabase is not configured." }
            val encodedUid = URLEncoder.encode(userId, "UTF-8")
            val response = executeRequest(
                method = "GET",
                urlString = "${config.normalizedUrl}/rest/v1/subtasks?user_id=eq.$encodedUid&select=*",
                config = config,
                accessToken = accessToken,
                body = null
            )
            if (response.code in 200..299) {
                json.decodeFromString<List<RemoteSubtaskDto>>(response.body)
            } else {
                throw SupabaseApiException(response.code, parseErrorMessage(response.code, response.body))
            }
        }
    }

    private data class HttpResponse(val code: Int, val body: String)

    private fun executeRequest(
        method: String,
        urlString: String,
        config: SupabaseConfig,
        accessToken: String?,
        body: String?,
        extraHeaders: Map<String, String> = emptyMap()
    ): HttpResponse {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("apikey", config.anonKey.trim())
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            } else {
                setRequestProperty("Authorization", "Bearer ${config.anonKey.trim()}")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }

        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            } ?: ""
            HttpResponse(code, text)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseErrorMessage(code: Int, rawBody: String): String {
        val extracted = runCatching {
            val obj = json.decodeFromString<JsonObject>(rawBody)
            obj["msg"]?.jsonPrimitive?.content
                ?: obj["error_description"]?.jsonPrimitive?.content
                ?: obj["message"]?.jsonPrimitive?.content
                ?: obj["error"]?.jsonPrimitive?.content
        }.getOrNull()
        return extracted?.takeIf { it.isNotBlank() } ?: "Supabase HTTP error $code"
    }
}
