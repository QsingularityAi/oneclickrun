package com.oneclickrun.data.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.SshCredentials

class SecureCredentialStorage(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val regularPrefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME_REGULAR,
        Context.MODE_PRIVATE
    )

    fun saveCredentials(credentials: SshCredentials) {
        securePrefs.edit().apply {
            putString(KEY_USERNAME, credentials.username)
            putString(KEY_AUTH_MODE, credentials.authMode.name)
            credentials.password?.let { putString(KEY_PASSWORD, it) }
            putBoolean(KEY_CREDENTIALS_SAVED, true)
            apply()
        }
    }

    fun loadCredentials(): SshCredentials? {
        if (!securePrefs.getBoolean(KEY_CREDENTIALS_SAVED, false)) {
            return null
        }

        val username = securePrefs.getString(KEY_USERNAME, null) ?: return null
        val authModeStr = securePrefs.getString(KEY_AUTH_MODE, AuthMode.PASSWORD.name)
        val authMode = try {
            AuthMode.valueOf(authModeStr ?: AuthMode.PASSWORD.name)
        } catch (e: Exception) {
            AuthMode.PASSWORD
        }
        val password = securePrefs.getString(KEY_PASSWORD, null)

        return SshCredentials(
            username = username,
            authMode = authMode,
            password = password
        )
    }

    fun clearCredentials() {
        securePrefs.edit().clear().apply()
    }

    fun isCredentialsSaved(): Boolean {
        return securePrefs.getBoolean(KEY_CREDENTIALS_SAVED, false)
    }

    fun getAuthMode(): AuthMode {
        val authModeStr = securePrefs.getString(KEY_AUTH_MODE, AuthMode.PASSWORD.name)
        return try {
            AuthMode.valueOf(authModeStr ?: AuthMode.PASSWORD.name)
        } catch (e: Exception) {
            AuthMode.PASSWORD
        }
    }

    fun setAuthMode(authMode: AuthMode) {
        securePrefs.edit().putString(KEY_AUTH_MODE, authMode.name).apply()
    }

    fun savePrivateKeyPath(path: String) {
        regularPrefs.edit().putString(KEY_PRIVATE_KEY_PATH, path).apply()
    }

    fun getPrivateKeyPath(): String? {
        return regularPrefs.getString(KEY_PRIVATE_KEY_PATH, null)
    }

    companion object {
        private const val PREFS_NAME = "secure_ssh_credentials"
        private const val PREFS_NAME_REGULAR = "ssh_preferences"
        private const val KEY_USERNAME = "ssh_username"
        private const val KEY_PASSWORD = "ssh_password"
        private const val KEY_AUTH_MODE = "ssh_auth_mode"
        private const val KEY_CREDENTIALS_SAVED = "credentials_saved"
        private const val KEY_PRIVATE_KEY_PATH = "private_key_path"
    }
}
