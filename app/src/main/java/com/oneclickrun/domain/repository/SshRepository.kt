package com.oneclickrun.domain.repository

import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import kotlinx.coroutines.flow.Flow

interface SshRepository {
    val connectionState: Flow<ConnectionState>
    val outputStream: Flow<String>

    suspend fun connect(credentials: SshCredentials, config: SshConfig): Result<Unit>
    suspend fun disconnect()
    suspend fun executeCommand(command: String): Result<Unit>

    suspend fun saveCredentials(credentials: SshCredentials)
    suspend fun loadCredentials(): SshCredentials?
    suspend fun clearCredentials()

    suspend fun savePrivateKey(keyData: ByteArray): Result<String>
    suspend fun loadPrivateKey(path: String): ByteArray?
}
