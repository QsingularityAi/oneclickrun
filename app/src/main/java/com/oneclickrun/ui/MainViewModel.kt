package com.oneclickrun.ui

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneclickrun.data.repository.SshRepositoryImpl
import com.oneclickrun.data.storage.SecureCredentialStorage
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import com.oneclickrun.domain.model.SshError
import com.oneclickrun.domain.usecase.ExecuteSshCommandUseCase
import com.oneclickrun.domain.usecase.ManageCredentialsUseCase
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class MainViewModel(
    private val executeSshCommandUseCase: ExecuteSshCommandUseCase,
    private val manageCredentialsUseCase: ManageCredentialsUseCase,
    private val credentialStorage: SecureCredentialStorage
) : ViewModel() {

    private val _connectionState = MutableLiveData<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: LiveData<ConnectionState> = _connectionState

    private val _logOutput = MutableLiveData<String>("")
    val logOutput: LiveData<String> = _logOutput

    private val _authMode = MutableLiveData<AuthMode>(AuthMode.PASSWORD)
    val authMode: LiveData<AuthMode> = _authMode

    private val _username = MutableLiveData<String>("")
    val username: LiveData<String> = _username

    private val _errorMessage = MutableLiveData<SshError?>(null)
    val errorMessage: LiveData<SshError?> = _errorMessage

    private val _isCredentialsSaved = MutableLiveData<Boolean>(false)
    val isCredentialsSaved: LiveData<Boolean> = _isCredentialsSaved

    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _credentialsSavedEvent = MutableLiveData<Boolean>()
    val credentialsSavedEvent: LiveData<Boolean> = _credentialsSavedEvent

    init {
        observeConnectionState()
        observeOutputStream()
        loadSavedCredentials()
    }

    private fun observeConnectionState() {
        executeSshCommandUseCase.connectionState
            .onEach { state -> _connectionState.postValue(state) }
            .launchIn(viewModelScope)
    }

    private fun observeOutputStream() {
        executeSshCommandUseCase.outputStream
            .onEach { output ->
                val currentOutput = _logOutput.value ?: ""
                _logOutput.postValue("$currentOutput\n$output")
            }
            .launchIn(viewModelScope)
    }

    private fun loadSavedCredentials() {
        viewModelScope.launch {
            val credentials = manageCredentialsUseCase.loadCredentials()
            credentials?.let {
                _username.value = it.username
                _authMode.value = it.authMode
                _isCredentialsSaved.value = true
            }
        }
    }

    fun executeCommand(username: String, password: String?) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val authMode = _authMode.value ?: AuthMode.PASSWORD

            val privateKey = if (authMode == AuthMode.PRIVATE_KEY) {
                val keyPath = credentialStorage.getPrivateKeyPath()
                if (keyPath != null) {
                    manageCredentialsUseCase.loadPrivateKey(keyPath)
                } else null
            } else null

            val credentials = SshCredentials(
                username = username,
                authMode = authMode,
                password = password,
                privateKey = privateKey
            )

            manageCredentialsUseCase.saveCredentials(
                username = username,
                authMode = authMode,
                password = password,
                privateKey = privateKey
            )

            appendToLog("[INFO] Starting SSH connection to ${SshConfig().host}...")

            val result = executeSshCommandUseCase(credentials)

            result.onFailure { error ->
                appendToLog("[ERROR] ${error.message}")
                _errorMessage.value = mapError(error)
            }

            result.onSuccess {
                appendToLog("[INFO] Command execution completed")
            }

            _isLoading.value = false
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            executeSshCommandUseCase.disconnect()
            appendToLog("[INFO] Disconnected from SSH server")
        }
    }

    fun clearLog() {
        _logOutput.value = ""
    }

    fun setAuthMode(mode: AuthMode) {
        _authMode.value = mode
        credentialStorage.setAuthMode(mode)
    }

    fun setUsername(name: String) {
        _username.value = name
    }

    fun appendToLog(message: String) {
        val currentOutput = _logOutput.value ?: ""
        val timestamp = java.text.SimpleDateFormat(
            "[yyyy-MM-dd HH:mm:ss] ",
            java.util.Locale.getDefault()
        ).format(java.util.Date())
        _logOutput.postValue("$currentOutput\n$timestamp$message")
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun savePrivateKey(keyData: ByteArray) {
        viewModelScope.launch {
            val result = manageCredentialsUseCase.savePrivateKey(keyData)
            result.onSuccess { path ->
                appendToLog("[INFO] Private key saved successfully")
            }
            result.onFailure { error ->
                appendToLog("[ERROR] Failed to save private key: ${error.message}")
            }
        }
    }

    fun onCredentialsSaved() {
        _credentialsSavedEvent.value = true
    }

    fun clearCredentialsSavedEvent() {
        _credentialsSavedEvent.value = false
    }

    private fun mapError(error: Throwable): SshError {
        return when {
            error.message?.contains("network", ignoreCase = true) == true ->
                SshError.NetworkUnreachable("Network error: Unable to reach host")
            error.message?.contains("auth", ignoreCase = true) == true ->
                SshError.AuthenticationFailed("Authentication failed")
            error.message?.contains("timeout", ignoreCase = true) == true ->
                SshError.Timeout("Connection timed out")
            error.message?.contains("io", ignoreCase = true) == true ->
                SshError.IoError("I/O error occurred")
            else -> SshError.Unknown(error.message ?: "An unexpected error occurred")
        }
    }
}
