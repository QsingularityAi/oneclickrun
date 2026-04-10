package com.oneclickrun.data.service

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import com.oneclickrun.domain.model.SshError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class SshService {

    private var session: Session? = null
    private var jsch: JSch? = null
    private val outputBuffer = CircularBuffer(4096)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connectionState = MutableSharedFlow<ConnectionState>(replay = 1)
    val connectionState: Flow<ConnectionState> = _connectionState

    private val _outputStream = MutableSharedFlow<String>(extraBufferCapacity = 100)
    val outputStream: Flow<String> = _outputStream

    private var inputCollectorJob: Job? = null
    private var stderrCollectorJob: Job? = null

    suspend fun connect(credentials: SshCredentials, config: SshConfig): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                _connectionState.emit(ConnectionState.Connecting)

                jsch = JSch()

                when (credentials.authMode) {
                    AuthMode.PASSWORD -> {
                        // For password auth, we don't add identity; we use UserInfo
                    }
                    AuthMode.PRIVATE_KEY -> {
                        credentials.privateKey?.let { keyData ->
                            jsch?.addIdentity(
                                "private_key",
                                keyData,
                                null,
                                credentials.privateKeyPassphrase?.toByteArray()
                            )
                        }
                    }
                }

                session = jsch?.getSession(
                    credentials.username,
                    config.host,
                    config.port
                )

                session?.let { sess ->
                    sess.timeout = config.connectionTimeoutMs
                    sess.setUserInfo(createUserInfo(credentials))

                    try {
                        sess.connect(config.connectionTimeoutMs)
                    } catch (e: Exception) {
                        val error = mapExceptionToError(e)
                        _connectionState.emit(ConnectionState.Error(error))
                        return@withContext Result.failure(Exception(error.toString()))
                    }

                    if (sess.isConnected) {
                        _connectionState.emit(ConnectionState.Connected)
                        Result.success(Unit)
                    } else {
                        val error = SshError.Unknown("Failed to establish connection")
                        _connectionState.emit(ConnectionState.Error(error))
                        Result.failure(Exception(error.toString()))
                    }
                } ?: run {
                    val error = SshError.Unknown("Failed to create SSH session")
                    _connectionState.emit(ConnectionState.Error(error))
                    Result.failure(Exception(error.toString()))
                }
            } catch (e: Exception) {
                val error = mapExceptionToError(e)
                _connectionState.emit(ConnectionState.Error(error))
                Result.failure(e)
            }
        }

    private fun createUserInfo(credentials: SshCredentials): UserInfo {
        return object : UserInfo {
            override fun getPassword(): String = credentials.password ?: ""

            override fun getPassphrase(): String = credentials.privateKeyPassphrase ?: ""

            override fun promptPassword(message: String): Boolean = true

            override fun promptPassphrase(message: String): Boolean = true

            override fun promptYesNo(message: String): Boolean = true

            override fun showMessage(message: String) {}
        }
    }

    suspend fun executeCommand(command: String, timeoutMs: Int = 30000): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                _connectionState.emit(ConnectionState.Executing)

                val sess = session
                if (sess == null || !sess.isConnected) {
                    val error = SshError.Unknown("Not connected to SSH server")
                    _connectionState.emit(ConnectionState.Error(error))
                    return@withContext Result.failure(Exception(error.toString()))
                }

                val channel = sess.openChannel("exec") as ChannelExec
                channel.setCommand(command)

                val stdout = ByteArrayOutputStream()
                val stderr = ByteArrayOutputStream()

                channel.outputStream = stdout
                channel.setErrStream(stderr)

                try {
                    channel.connect(timeoutMs)
                } catch (e: Exception) {
                    val error = mapExceptionToError(e)
                    _connectionState.emit(ConnectionState.Error(error))
                    channel.disconnect()
                    return@withContext Result.failure(Exception(error.toString()))
                }

                inputCollectorJob = serviceScope.launch {
                    collectStdout(channel)
                }

                stderrCollectorJob = serviceScope.launch {
                    collectStderr(channel, stderr)
                }

                inputCollectorJob?.join()
                stderrCollectorJob?.join()

                val stdoutContent = stdout.toString()
                val stderrContent = stderr.toString()

                if (stdoutContent.isNotEmpty()) {
                    val lines = stdoutContent.lines()
                    for (line in lines) {
                        if (line.isNotEmpty()) {
                            outputBuffer.append("[STDOUT] $line")
                            _outputStream.emit("[STDOUT] $line")
                        }
                    }
                }
                if (stderrContent.isNotEmpty()) {
                    val lines = stderrContent.lines()
                    for (line in lines) {
                        if (line.isNotEmpty()) {
                            outputBuffer.append("[STDERR] $line")
                            _outputStream.emit("[STDERR] $line")
                        }
                    }
                }

                channel.disconnect()

                val exitStatus = channel.exitStatus
                if (exitStatus == 0) {
                    _connectionState.emit(ConnectionState.Connected)
                    Result.success(Unit)
                } else {
                    val error = SshError.IoError("Command exited with status $exitStatus")
                    _connectionState.emit(ConnectionState.Error(error))
                    Result.failure(Exception(error.toString()))
                }
            } catch (e: Exception) {
                val error = mapExceptionToError(e)
                _connectionState.emit(ConnectionState.Error(error))
                Result.failure(e)
            }
        }

    private suspend fun collectStdout(channel: ChannelExec) {
        try {
            val inputStream = channel.inputStream
            val buffer = ByteArray(1024)
            while (!channel.isClosed) {
                try {
                    while (inputStream.available() > 0) {
                        val len = inputStream.read(buffer)
                        if (len > 0) {
                            val line = String(buffer, 0, len)
                            outputBuffer.append("[STDOUT] $line")
                            _outputStream.emit("[STDOUT] $line")
                        }
                    }
                    delay(50)
                } catch (e: Exception) {
                    break
                }
            }
        } catch (e: Exception) {
            // Ignore collection errors
        }
    }

    private suspend fun collectStderr(channel: ChannelExec, stderr: ByteArrayOutputStream) {
        try {
            val errorStream = channel.extInputStream
            val buffer = ByteArray(1024)
            while (!channel.isClosed) {
                try {
                    while (errorStream.available() > 0) {
                        val len = errorStream.read(buffer)
                        if (len > 0) {
                            val line = String(buffer, 0, len)
                            outputBuffer.append("[STDERR] $line")
                            _outputStream.emit("[STDERR] $line")
                        }
                    }
                    delay(50)
                } catch (e: Exception) {
                    break
                }
            }
        } catch (e: Exception) {
            // Ignore collection errors
        }
    }

    fun disconnect() {
        serviceScope.launch {
            inputCollectorJob?.cancelAndJoin()
            stderrCollectorJob?.cancelAndJoin()
        }
        try {
            session?.disconnect()
        } catch (e: Exception) {
            // Ignore disconnect errors
        } finally {
            session = null
            serviceScope.launch {
                _connectionState.emit(ConnectionState.Disconnected)
            }
        }
    }

    fun getBufferedOutput(): String = outputBuffer.getContent()

    private fun mapExceptionToError(e: Exception): SshError {
        return when {
            e.message?.contains("Connection refused", ignoreCase = true) == true ->
                SshError.NetworkUnreachable("Connection refused: Unable to reach host")
            e.message?.contains("Network is unreachable", ignoreCase = true) == true ->
                SshError.NetworkUnreachable("Network unreachable")
            e.message?.contains("Connection timed out", ignoreCase = true) == true ||
            e.message?.contains("timeout", ignoreCase = true) == true ->
                SshError.Timeout("Connection timed out")
            e.message?.contains("Auth", ignoreCase = true) == true ||
            e.message?.contains("auth", ignoreCase = true) == true ||
            e.message?.contains("authentication", ignoreCase = true) == true ->
                SshError.AuthenticationFailed("Authentication failed")
            e.message?.contains("EOF", ignoreCase = true) == true ->
                SshError.IoError("Connection closed by remote host")
            e.message?.contains("Socket", ignoreCase = true) == true ->
                SshError.NetworkUnreachable("Network error: ${e.message}")
            else -> SshError.Unknown(e.message ?: "Unknown error occurred")
        }
    }
}
