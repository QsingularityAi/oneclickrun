package com.oneclickrun.domain.usecase

import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import com.oneclickrun.domain.repository.SshRepository
import kotlinx.coroutines.flow.Flow

class ExecuteSshCommandUseCase(
    private val repository: SshRepository
) {
    val connectionState: Flow<ConnectionState> = repository.connectionState
    val outputStream: Flow<String> = repository.outputStream

    suspend operator fun invoke(
        credentials: SshCredentials,
        config: SshConfig = SshConfig()
    ): Result<Unit> {
        return repository.connect(credentials, config).mapCatching {
            repository.executeCommand(config.command)
        }
    }

    suspend fun disconnect() {
        repository.disconnect()
    }
}

class ManageCredentialsUseCase(
    private val repository: SshRepository
) {
    suspend fun saveCredentials(
        username: String,
        authMode: AuthMode,
        password: String?,
        privateKey: ByteArray? = null
    ) {
        val credentials = SshCredentials(
            username = username,
            authMode = authMode,
            password = password,
            privateKey = privateKey
        )
        repository.saveCredentials(credentials)
    }

    suspend fun loadCredentials(): SshCredentials? = repository.loadCredentials()

    suspend fun clearCredentials() = repository.clearCredentials()

    suspend fun savePrivateKey(keyData: ByteArray): Result<String> =
        repository.savePrivateKey(keyData)

    suspend fun loadPrivateKey(path: String): ByteArray? =
        repository.loadPrivateKey(path)
}
