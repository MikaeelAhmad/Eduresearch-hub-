package com.eduresearchhub.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Guest-first Supabase Auth + Edge Function client.
 * Only the public Supabase project URL/key are configured on-device.
 * Gemini credentials remain exclusively in Supabase Function secrets.
 */
object SupabaseAiClient {
    // Public Supabase project configuration. Publishable keys are intended for client apps.
    private const val DEFAULT_SUPABASE_URL = "https://jiwkhgckbvjzpzzxdbfs.supabase.co"
    private const val DEFAULT_SUPABASE_PUBLIC_KEY = "sb_publishable_vZcFCXazW2LwjE8OSy7UJQ_sqKMK_it"

    suspend fun generate(context: Context, tool: String, prompt: String, language: String = "", attachmentMimeType: String? = null, attachmentBase64: String? = null): String =
        withContext(Dispatchers.IO) {
            require(prompt.isNotBlank() && prompt.length <= 12_000) { "Prompt must be between 1 and 12,000 characters." }
            val prefs = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
            val base = (prefs.getString("supabase_url", null) ?: DEFAULT_SUPABASE_URL).trimEnd('/')
            val publicKey = prefs.getString("supabase_anon_key", null) ?: DEFAULT_SUPABASE_PUBLIC_KEY
            require(base.startsWith("https://")) { "Supabase URL must use HTTPS." }

            // Prefer the verified account session when the user has signed in. Keep the
            // existing anonymous session as a guest fallback so current AI access remains intact.
            val accountSession = try { SupabaseAuthClient.restoreSession(context) } catch (_: Exception) { null }
            var accessToken = accountSession?.accessToken ?: prefs.getString("supabase_ai_access_token", null)
            if (accessToken.isNullOrBlank()) {
                val auth = requestJson(
                    "$base/auth/v1/signup",
                    "POST",
                    publicKey,
                    null,
                    JSONObject().put("data", JSONObject()).toString(),
                    25_000
                )
                accessToken = auth.optString("access_token").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(auth.optString("msg").ifBlank {
                        "Guest sign-in failed. Enable anonymous sign-ins in Supabase Auth."
                    })
                // Access tokens are scoped to this app's private preferences and are never logged.
                prefs.edit().putString("supabase_ai_access_token", accessToken).apply()
            }

            val payload = JSONObject()
                .put("tool", tool)
                .put("prompt", prompt)
                .put("language", language)
            if (!attachmentMimeType.isNullOrBlank() && !attachmentBase64.isNullOrBlank()) {
                require(attachmentMimeType == "application/pdf" || attachmentMimeType in setOf("image/jpeg", "image/png", "image/webp", "image/gif")) {
                    "AI can read PDF, JPEG, PNG, WEBP and GIF attachments. Convert other document formats to PDF or TXT."
                }
                require(attachmentBase64.length <= 11_200_000) { "Attachment is too large for AI processing." }
                payload.put("attachment", JSONObject().put("mimeType", attachmentMimeType).put("data", attachmentBase64))
            }
            try {
                val result = requestJson(
                    "$base/functions/v1/ai-generate",
                    "POST",
                    publicKey,
                    accessToken,
                    payload.toString(),
                    if (!attachmentMimeType.isNullOrBlank() && !attachmentBase64.isNullOrBlank()) 120_000 else 60_000
                )
                result.optString("text").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(result.optString("error").ifBlank { "AI returned an empty response." })
            } catch (error: AiHttpException) {
                if (error.status == 401 || error.status == 403) {
                    if (accountSession == null) prefs.edit().remove("supabase_ai_access_token").apply()
                    throw IllegalStateException("AI session expired or is not authorised. Sign in again if the problem continues.")
                }
                throw error
            }
        }


    suspend fun generateImage(context: Context, prompt: String, aspectRatio: String = "1:1"): JSONObject =
        withContext(Dispatchers.IO) {
            require(prompt.isNotBlank() && prompt.length <= 4000) { "Image prompt must be between 5 and 4,000 characters." }
            val prefs = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
            val base = (prefs.getString("supabase_url", null) ?: DEFAULT_SUPABASE_URL).trimEnd('/')
            val publicKey = prefs.getString("supabase_anon_key", null) ?: DEFAULT_SUPABASE_PUBLIC_KEY
            require(base.startsWith("https://")) { "Supabase URL must use HTTPS." }
            val accountSession = try { SupabaseAuthClient.restoreSession(context) } catch (_: Exception) { null }
            var accessToken = accountSession?.accessToken ?: prefs.getString("supabase_ai_access_token", null)
            if (accessToken.isNullOrBlank()) {
                val auth = requestJson("$base/auth/v1/signup", "POST", publicKey, null, JSONObject().put("data", JSONObject()).toString(), 25_000)
                accessToken = auth.optString("access_token").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(auth.optString("msg").ifBlank { "Guest sign-in failed. Enable anonymous sign-ins in Supabase Auth." })
                prefs.edit().putString("supabase_ai_access_token", accessToken).apply()
            }
            val payload = JSONObject().put("prompt", prompt).put("aspectRatio", aspectRatio)
            requestJson("$base/functions/v1/ai-image-generate", "POST", publicKey, accessToken, payload.toString(), 120_000, 12_000_000)
        }

    private fun requestJson(
        address: String,
        method: String,
        publicKey: String,
        bearer: String?,
        payload: String,
        timeoutMs: Int,
        maxResponseChars: Int = 1_000_000
    ): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", publicKey)
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
        }
        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val text = reader.readText()
                if (text.length > maxResponseChars) throw IllegalStateException("AI response exceeded the safety limit.")
                text
            }.orEmpty()
            val json = try { JSONObject(response) } catch (_: Exception) { JSONObject() }
            if (status !in 200..299) {
                val message = json.optString("error").ifBlank { json.optString("msg") }
                    .ifBlank { "AI service returned HTTP $status." }
                throw AiHttpException(status, message)
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    private class AiHttpException(val status: Int, message: String) : IllegalStateException(message)
}
