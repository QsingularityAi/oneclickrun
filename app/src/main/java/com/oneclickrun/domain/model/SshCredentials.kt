package com.oneclickrun.domain.model

enum class AuthMode {
    PASSWORD,
    PRIVATE_KEY
}

data class SshCredentials(
    val username: String,
    val authMode: AuthMode,
    val password: String? = null,
    val privateKey: ByteArray? = null,
    val privateKeyPassphrase: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as SshCredentials
        if (username != other.username) return false
        if (authMode != other.authMode) return false
        if (password != other.password) return false
        if (privateKey != null) {
            if (other.privateKey == null) return false
            if (!privateKey.contentEquals(other.privateKey)) return false
        } else if (other.privateKey != null) return false
        if (privateKeyPassphrase != other.privateKeyPassphrase) return false
        return true
    }

    override fun hashCode(): Int {
        var result = username.hashCode()
        result = 31 * result + authMode.hashCode()
        result = 31 * result + (password?.hashCode() ?: 0)
        result = 31 * result + (privateKey?.contentHashCode() ?: 0)
        result = 31 * result + (privateKeyPassphrase?.hashCode() ?: 0)
        return result
    }
}
