package com.eduresearchhub.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Password authentication for Supabase Auth.
 *
 * Session tokens are encrypted with an AES-GCM key held by Android Keystore.
 * The publishable key is public client configuration; service-role and provider
 * secrets must never be placed in this app.
 */
object SupabaseAuthClient {
    private const val BASE_URL = "https://jiwkhgckbvjzpzzxdbfs.supabase.co"
    private const val PUBLIC_KEY = "sb_publishable_vZcFCXazW2LwjE8OSy7UJQ_sqKMK_it"
    private const val KEY_ALIAS = "eduresearch.supabase.session.v1"
    private const val PREFS = "eduresearch_auth_secure"
    private const val SESSION_KEY = "encrypted_session"

    data class Session(
        val accessToken: String,
        val refreshToken: String,
        val userId: String,
        val email: String?,
        val expiresAtEpochSeconds: Long
    )

    data class SignUpResult(
        val userId: String?,
        val email: String?,
        val confirmationRequired: Boolean,
        val session: Session?
    )

    suspend fun signIn(context: Context, email: String, password: String): Session =
        withContext(Dispatchers.IO) {
            requireValidCredentials(email, password)
            val response = request(
                "$BASE_URL/auth/v1/token?grant_type=password",
                "POST",
                JSONObject().put("email", email.trim()).put("password", password)
            )
            val session = response.toSession()
            saveSession(context, session)
            session
        }

    suspend fun signUp(
        context: Context,
        email: String,
        password: String,
        fullName: String
    ): SignUpResult = withContext(Dispatchers.IO) {
        requireValidCredentials(email, password)
        require(fullName.isNotBlank() && fullName.trim().length <= 120) {
            "Enter your name (maximum 120 characters)."
        }
        val response = request(
            "$BASE_URL/auth/v1/signup",
            "POST",
            JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", JSONObject().put("full_name", fullName.trim()))
        )
        val user = response.optJSONObject("user") ?: response
        val userId = user.optString("id").takeIf { it.isNotBlank() }
        val token = response.optString("access_token")
        val session = if (token.isNotBlank()) response.toSession() else null
        if (session != null) saveSession(context, session)
        SignUpResult(
            userId = userId,
            email = user.optString("email").takeIf { it.isNotBlank() },
            confirmationRequired = session == null,
            session = session
        )
    }

    suspend fun restoreSession(context: Context): Session? = withContext(Dispatchers.IO) {
        val current = readSession(context) ?: return@withContext null
        // Refresh shortly before expiry so callers don't receive a token about to expire.
        if (current.expiresAtEpochSeconds > System.currentTimeMillis() / 1000L + 90L) {
            return@withContext current
        }
        if (current.refreshToken.isBlank()) {
            clearSession(context)
            return@withContext null
        }
        try {
            val refreshed = request(
                "$BASE_URL/auth/v1/token?grant_type=refresh_token",
                "POST",
                JSONObject().put("refresh_token", current.refreshToken)
            ).toSession()
            saveSession(context, refreshed)
            refreshed
        } catch (error: Exception) {
            // Preserve the encrypted session on transient network errors; clear only
            // when the refresh token is rejected by Auth.
            if (error is AuthHttpException && error.status in 400..403) clearSession(context)
            throw error
        }
    }

    suspend fun signOut(context: Context) = withContext(Dispatchers.IO) {
        val session = readSession(context)
        try {
            if (session != null) {
                request(
                    "$BASE_URL/auth/v1/logout",
                    "POST",
                    JSONObject(),
                    session.accessToken
                )
            }
        } finally {
            clearSession(context)
        }
    }

    suspend fun requestPasswordReset(email: String) = withContext(Dispatchers.IO) {
        require(email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Enter a valid email address."
        }
        request(
            "$BASE_URL/auth/v1/recover",
            "POST",
            JSONObject()
                .put("email", email.trim())
                .put("redirect_to", "eduresearchhub://auth/reset")
        )
    }

    suspend fun updatePassword(recoveryAccessToken: String, newPassword: String) = withContext(Dispatchers.IO) {
        require(recoveryAccessToken.isNotBlank()) { "The password reset link is invalid or expired. Request a new link." }
        require(newPassword.length in 8..128) { "Password must contain between 8 and 128 characters." }
        request(
            "$BASE_URL/auth/v1/user",
            "PUT",
            JSONObject().put("password", newPassword),
            recoveryAccessToken
        )
    }

    data class AcademicProfile(
        val fullName: String,
        val academicLevel: String,
        val programme: String,
        val researchInterests: String,
        val country: String
    )

    suspend fun fetchProfile(context: Context): AcademicProfile? = withContext(Dispatchers.IO) {
        val session = restoreSession(context) ?: return@withContext null
        val address = "$BASE_URL/rest/v1/profiles?id=eq.${session.userId}&select=full_name,academic_level,programme,research_interests,country"
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", PUBLIC_KEY)
            setRequestProperty("Authorization", "Bearer ${session.accessToken}")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw AuthHttpException(status, "Could not load your academic profile (HTTP $status).")
            val row = org.json.JSONArray(body).optJSONObject(0) ?: return@withContext null
            val interests = row.optJSONArray("research_interests") ?: org.json.JSONArray()
            AcademicProfile(
                fullName = row.optString("full_name").takeUnless { it == "null" }.orEmpty(),
                academicLevel = row.optString("academic_level").takeUnless { it == "null" }.orEmpty(),
                programme = row.optString("programme").takeUnless { it == "null" }.orEmpty(),
                researchInterests = (0 until interests.length()).mapNotNull { interests.optString(it).takeIf(String::isNotBlank) }.joinToString(", "),
                country = row.optString("country").takeUnless { it == "null" }.orEmpty().ifBlank { "Nigeria" }
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun updateProfile(
        context: Context,
        fullName: String,
        academicLevel: String,
        programme: String,
        researchInterests: String,
        country: String
    ) = withContext(Dispatchers.IO) {
        val session = restoreSession(context)
            ?: throw IllegalStateException("Sign in again before saving your profile.")
        require(fullName.isNotBlank() && fullName.length <= 120) { "Enter your full name (maximum 120 characters)." }
        require(academicLevel.length <= 80 && programme.length <= 160) { "One of the profile fields is too long." }
        require(researchInterests.length <= 1000 && country.isNotBlank() && country.length <= 80) {
            "Check your research interests and country."
        }
        val interests = researchInterests.split(",", ";", "\\n")
            .map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
        request(
            "$BASE_URL/rest/v1/profiles?id=eq.${session.userId}",
            "PATCH",
            JSONObject()
                .put("full_name", fullName.trim())
                .put("academic_level", academicLevel.trim().ifBlank { JSONObject.NULL })
                .put("programme", programme.trim().ifBlank { JSONObject.NULL })
                .put("research_interests", org.json.JSONArray(interests))
                .put("country", country.trim())
                .put("onboarding_completed", true),
            session.accessToken
        )
    }

    fun currentSession(context: Context): Session? = readSession(context)

    private fun requireValidCredentials(email: String, password: String) {
        require(email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Enter a valid email address."
        }
        require(password.length >= 8) { "Password must contain at least 8 characters." }
        require(password.length <= 128) { "Password is too long." }
    }

    private fun JSONObject.toSession(): Session {
        val access = optString("access_token")
        val refresh = optString("refresh_token")
        val user = optJSONObject("user") ?: JSONObject()
        val id = user.optString("id")
        if (access.isBlank() || refresh.isBlank() || id.isBlank()) {
            throw IllegalStateException(
                optString("msg").ifBlank {
                    "Authentication did not return a complete session. Check email confirmation settings."
                }
            )
        }
        val expiresIn = optLong("expires_in", 3600L).coerceIn(60L, 86_400L)
        return Session(
            accessToken = access,
            refreshToken = refresh,
            userId = id,
            email = user.optString("email").takeIf { it.isNotBlank() },
            expiresAtEpochSeconds = System.currentTimeMillis() / 1000L + expiresIn
        )
    }

    private fun saveSession(context: Context, session: Session) {
        val json = JSONObject()
            .put("access_token", session.accessToken)
            .put("refresh_token", session.refreshToken)
            .put("user_id", session.userId)
            .put("email", session.email ?: JSONObject.NULL)
            .put("expires_at", session.expiresAtEpochSeconds)
            .toString()
        val encrypted = encrypt(json.toByteArray(Charsets.UTF_8))
        check(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(SESSION_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .commit()
        ) { "Could not securely save the sign-in session on this device." }
    }

    private fun readSession(context: Context): Session? {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(SESSION_KEY, null) ?: return null
        return try {
            val decoded = Base64.decode(encoded, Base64.NO_WRAP)
            val json = JSONObject(String(decrypt(decoded), Charsets.UTF_8))
            Session(
                accessToken = json.getString("access_token"),
                refreshToken = json.getString("refresh_token"),
                userId = json.getString("user_id"),
                email = json.optString("email").takeIf { it.isNotBlank() && it != "null" },
                expiresAtEpochSeconds = json.getLong("expires_at")
            )
        } catch (error: Exception) {
            // If the Keystore key is invalidated or ciphertext is corrupt, fail closed.
            clearSession(context)
            null
        }
    }

    private fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(SESSION_KEY).commit()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + ciphertext
    }

    private fun decrypt(value: ByteArray): ByteArray {
        require(value.isNotEmpty()) { "Encrypted session is empty." }
        val ivSize = value[0].toInt() and 0xff
        require(ivSize in 12..16 && value.size > 1 + ivSize) { "Encrypted session is invalid." }
        val iv = value.copyOfRange(1, 1 + ivSize)
        val ciphertext = value.copyOfRange(1 + ivSize, value.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun request(
        address: String,
        method: String,
        payload: JSONObject,
        bearer: String? = null
    ): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", PUBLIC_KEY)
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(body) } catch (_: Exception) { JSONObject() }
            if (status !in 200..299) {
                val message = json.optString("msg")
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optString("error_description") }
                    .ifBlank { json.optString("error") }
                    .ifBlank { "Authentication request failed (HTTP $status)." }
                throw AuthHttpException(status, message)
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    class AuthHttpException(val status: Int, message: String) : IllegalStateException(message)
}
