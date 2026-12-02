package com.raiyan.habbitwell_final_revisi

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Menyimpan akun dan sesi pengguna secara lokal.
 * Password disimpan sebagai hash SHA-256, bukan teks asli.
 * Nanti saat API/database siap, bagian ini diganti dengan autentikasi server.
 */
object UserSession {

    private const val PREF_NAME = "habitwell_session"
    private const val KEY_NAME = "name"
    private const val KEY_EMAIL = "email"
    private const val KEY_REMEMBERED_EMAIL = "remembered_email"
    private const val KEY_ACCOUNTS = "accounts"
    private const val KEY_LOGGED_IN = "logged_in"
    private const val KEY_PHOTO_URI = "photo_uri"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun register(context: Context, name: String, email: String, password: String): Boolean {
        val accounts = accounts(context)
        val key = emailKey(email)
        if (accounts.has(key)) return false
        accounts.put(key, JSONObject().apply {
            put("name", name)
            put("email", email.trim())
            put("passwordHash", hash(password))
        })
        prefs(context).edit { putString(KEY_ACCOUNTS, accounts.toString()) }
        saveCurrentUser(context, name, email.trim())
        return true
    }

    fun login(context: Context, email: String, password: String): LoginResult {
        val accounts = accounts(context)
        val account = accounts.optJSONObject(emailKey(email))
            ?: return LoginResult.NotFound
        if (account.optString("passwordHash") != hash(password)) return LoginResult.WrongPassword
        saveCurrentUser(context, account.optString("name"), account.optString("email", email.trim()))
        return LoginResult.Success
    }

    fun saveCurrentUser(context: Context, name: String, email: String) {
        val photo = accounts(context).optJSONObject(emailKey(email))?.optString("photoUri").orEmpty()
        prefs(context).edit {
            putString(KEY_NAME, name)
            putString(KEY_EMAIL, email)
            putBoolean(KEY_LOGGED_IN, true)
            putString(KEY_PHOTO_URI, photo)
        }
    }

    fun isLoggedIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOGGED_IN, false) && getEmail(context).isNotEmpty()

    fun logout(context: Context) {
        // Foto profil tetap tersimpan per akun (di accounts JSON) agar tidak hilang saat logout.
        prefs(context).edit {
            putBoolean(KEY_LOGGED_IN, false)
            remove(KEY_NAME)
            remove(KEY_EMAIL)
            remove(KEY_PHOTO_URI)
        }
    }

    fun getName(context: Context): String =
        prefs(context).getString(KEY_NAME, "").orEmpty()

    fun getEmail(context: Context): String =
        prefs(context).getString(KEY_EMAIL, "").orEmpty()

    fun getPhotoUri(context: Context): String =
        prefs(context).getString(KEY_PHOTO_URI, "").orEmpty()

    fun setPhotoUri(context: Context, uri: String) {
        prefs(context).edit { putString(KEY_PHOTO_URI, uri) }
        val email = getEmail(context)
        if (email.isEmpty()) return
        val accts = accounts(context)
        val key = emailKey(email)
        val account = accts.optJSONObject(key) ?: JSONObject()
        account.put("photoUri", uri)
        accts.put(key, account)
        prefs(context).edit { putString(KEY_ACCOUNTS, accts.toString()) }
    }

    fun verifyPassword(context: Context, email: String, password: String): Boolean {
        val account = accounts(context).optJSONObject(emailKey(email)) ?: return false
        return account.optString("passwordHash") == hash(password)
    }

    fun updateProfile(
        context: Context,
        oldEmail: String,
        name: String,
        email: String,
        newPassword: String?
    ): Boolean {
        val accounts = accounts(context)
        val oldKey = emailKey(oldEmail)
        val account = accounts.optJSONObject(oldKey) ?: JSONObject()
        val newKey = emailKey(email)
        if (newKey != oldKey && accounts.has(newKey)) return false
        accounts.remove(oldKey)
        account.put("name", name)
        account.put("email", email.trim())
        if (!newPassword.isNullOrEmpty()) account.put("passwordHash", hash(newPassword))
        val photo = getPhotoUri(context)
        if (photo.isNotEmpty()) account.put("photoUri", photo)
        accounts.put(newKey, account)
        prefs(context).edit { putString(KEY_ACCOUNTS, accounts.toString()) }
        saveCurrentUser(context, name, email.trim())
        syncRememberedEmail(context, oldEmail, email.trim())
        return true
    }

    fun hasAccount(context: Context, email: String): Boolean =
        accounts(context).has(emailKey(email))

    /** Isi email kosong untuk menghapus email yang diingat. */
    fun setRememberedEmail(context: Context, email: String) {
        prefs(context).edit { putString(KEY_REMEMBERED_EMAIL, email.trim()) }
    }

    fun getRememberedEmail(context: Context): String =
        prefs(context).getString(KEY_REMEMBERED_EMAIL, "").orEmpty()

    private fun syncRememberedEmail(context: Context, oldEmail: String, newEmail: String) {
        if (getRememberedEmail(context).equals(oldEmail, ignoreCase = true)) {
            setRememberedEmail(context, newEmail)
        }
    }

    private fun accounts(context: Context): JSONObject {
        val raw = prefs(context).getString(KEY_ACCOUNTS, "{}").orEmpty()
        return runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
    }

    private fun emailKey(email: String): String = email.trim().lowercase()

    private fun hash(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    sealed class LoginResult {
        data object Success : LoginResult()
        data object NotFound : LoginResult()
        data object WrongPassword : LoginResult()
    }
}