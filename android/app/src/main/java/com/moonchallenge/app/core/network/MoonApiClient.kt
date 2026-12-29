package com.moonchallenge.app.core.network

import com.moonchallenge.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class MoonApiClient(
    private val baseUrl: String = BuildConfig.API_BASE_URL,
    private val client: OkHttpClient = OkHttpClient(),
) {
    val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun get(path: String, token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl$path")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                res.body?.string().orEmpty()
            }
        }
    }

    suspend fun post(path: String, bodyJson: String, token: String? = null): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val builder = Request.Builder()
                    .url("$baseUrl$path")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                if (token != null) builder.addHeader("Authorization", "Bearer $token")
                client.newCall(builder.build()).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code}")
                    res.body?.string().orEmpty()
                }
            }
        }

    suspend fun patch(path: String, bodyJson: String, token: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl$path")
                    .addHeader("Authorization", "Bearer $token")
                    .patch(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code}")
                    res.body?.string().orEmpty()
                }
            }
        }

    suspend fun getPublic(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl$path")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                res.body?.string().orEmpty()
            }
        }
    }

    suspend fun delete(path: String, token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl$path")
                .addHeader("Authorization", "Bearer $token")
                .delete()
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                res.body?.string().orEmpty()
            }
        }
    }

    fun emblemUrl(slug: String): String = "$baseUrl/v1/emblems/$slug"
}
