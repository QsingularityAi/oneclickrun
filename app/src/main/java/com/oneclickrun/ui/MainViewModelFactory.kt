package com.oneclickrun.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import android.content.Context
import com.oneclickrun.data.repository.SshRepositoryImpl
import com.oneclickrun.data.storage.SecureCredentialStorage
import com.oneclickrun.domain.usecase.ExecuteSshCommandUseCase
import com.oneclickrun.domain.usecase.ManageCredentialsUseCase

class MainViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            val repository = SshRepositoryImpl(context.applicationContext)
            val credentialStorage = SecureCredentialStorage(context.applicationContext)
            val executeUseCase = ExecuteSshCommandUseCase(repository)
            val manageCredentialsUseCase = ManageCredentialsUseCase(repository)
            return MainViewModel(executeUseCase, manageCredentialsUseCase, credentialStorage) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
