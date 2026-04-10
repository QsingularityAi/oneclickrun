package com.oneclickrun.data.repository

import android.content.Context
import com.oneclickrun.data.service.CircularBuffer
import com.oneclickrun.data.service.SshService
import com.oneclickrun.data.storage.SecureCredentialStorage
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import com.oneclickrun.domain.model.SshError
import com.oneclickrun.domain.repository.SshRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class SshRepositoryImpl(
    private val context: Context
) : SshRepository {

    private val sshService = SshService()
    private val credentialStorage = SecureCredentialStorage(context)
    private val outputBuffer = CircularBuffer(4096)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _connectionState = MutableSharedFlow<ConnectionState>(replay = 1)
    override val connectionState: Flow<ConnectionState> = _connectionState

    private val _outputStream = MutableSharedFlow<String>(extraBufferCapacity = 100)
    override val outputStream: Flow<String> = _outputStream

    init {
        scope.launch {
            sshService.connectionState.collect { state ->
                _connectionState.emit(state)
            }
        }
        scope.launch {
            sshService.outputStream.collect { output ->
                outputBuffer.append(output)
                _outputStream.emit(output)
            }
        }
    }

    override suspend fun connect(credentials: SshCredentials, config: SshConfig): Result<Unit> {
        return sshService.connect(credentials, config)
    }

    override suspend fun disconnect() {
        sshService.disconnect()
    }

    override suspend fun executeCommand(command: String): Result<Unit> {
        return sshService.executeCommand(command)
    }

    override suspend fun saveCredentials(credentials: SshCredentials) {
        credentialStorage.saveCredentials(credentials)
    }

    override suspend fun loadCredentials(): SshCredentials? {
        return credentialStorage.loadCredentials()
    }

    override suspend fun clearCredentials() {
        credentialStorage.clearCredentials()
    }

    override suspend fun savePrivateKey(keyData: ByteArray): Result<String> {
        return try {
            val keyDir = File(context.filesDir, "keys")
            if (!keyDir.exists()) {
                keyDir.mkdirs()
            }
            val keyFile = File(keyDir, "ssh_private_key_${System.currentTimeMillis()}")
            FileOutputStream(keyFile).use { fos ->
                fos.write(keyData)
            }
            credentialStorage.savePrivateKeyPath(keyFile.absolutePath)
            Result.success(keyFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun loadPrivateKey(path: String): ByteArray? {
        return try {
            val keyFile = File(path)
            if (keyFile.exists()) {
                keyFile.readBytes()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
