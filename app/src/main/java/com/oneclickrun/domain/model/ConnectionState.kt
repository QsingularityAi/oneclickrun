package com.oneclickrun.domain.model

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data object Connected : ConnectionState()
    data object Executing : ConnectionState()
    data class Error(val error: SshError) : ConnectionState()
}

sealed class SshError {
    data class NetworkUnreachable(val message: String) : SshError()
    data class AuthenticationFailed(val message: String) : SshError()
    data class Timeout(val message: String) : SshError()
    data class IoError(val message: String) : SshError()
    data class Unknown(val message: String) : SshError()
}
