package com.oneclickrun.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.oneclickrun.R
import com.oneclickrun.databinding.ActivityMainBinding
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshError
import java.io.BufferedReader
import java.io.File
import java.io.FileReader

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCredentialsDialog()
        } else {
            showPermissionDeniedSnackbar()
        }
    }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { fileUri ->
            try {
                val inputStream = contentResolver.openInputStream(fileUri)
                val keyData = inputStream?.readBytes()
                inputStream?.close()
                keyData?.let {
                    viewModel.savePrivateKey(it)
                    viewModel.setAuthMode(AuthMode.PRIVATE_KEY)
                    showSnackbar(getString(R.string.load_key) + ": Success")
                }
            } catch (e: Exception) {
                showSnackbar("Failed to load key: ${e.message}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        viewModel = ViewModelProvider(
            this,
            MainViewModelFactory(applicationContext)
        )[MainViewModel::class.java]

        setupUI()
        observeViewModel()
    }

    private fun setupUI() {
        binding.executeButton.setOnClickListener {
            if (hasInternetPermission()) {
                showCredentialsDialog()
            } else {
                requestInternetPermission()
            }
        }

        binding.clearLogButton.setOnClickListener {
            viewModel.clearLog()
        }
    }

    private fun observeViewModel() {
        viewModel.connectionState.observe(this) { state ->
            updateConnectionUI(state)
        }

        viewModel.logOutput.observe(this) { output ->
            binding.logTextView.text = output
            binding.logScrollView.post {
                binding.logScrollView.fullScroll(android.view.View.FOCUS_DOWN)
            }
        }

        viewModel.authMode.observe(this) { mode ->
            // Auth mode changed
        }

        viewModel.errorMessage.observe(this) { error ->
            error?.let { showErrorDialog(it) }
        }

        viewModel.isLoading.observe(this) { isLoading ->
            binding.executeButton.isEnabled = !isLoading && hasInternetPermission()
        }
    }

    private fun updateConnectionUI(state: ConnectionState) {
        val (statusText, statusColor, buttonEnabled) = when (state) {
            is ConnectionState.Disconnected -> Triple(
                getString(R.string.disconnected),
                R.color.status_disconnected,
                true
            )
            is ConnectionState.Connecting -> Triple(
                getString(R.string.connecting),
                R.color.status_connecting,
                false
            )
            is ConnectionState.Connected -> Triple(
                getString(R.string.connected),
                R.color.status_connected,
                true
            )
            is ConnectionState.Executing -> Triple(
                getString(R.string.executing),
                R.color.status_connecting,
                false
            )
            is ConnectionState.Error -> Triple(
                getString(R.string.error_unknown),
                R.color.status_error,
                true
            )
        }

        binding.statusText.text = statusText
        binding.statusIndicator.setBackgroundColor(
            ContextCompat.getColor(this, statusColor)
        )
        binding.executeButton.isEnabled = buttonEnabled && hasInternetPermission()
    }

    private fun showCredentialsDialog() {
        val savedUsername = viewModel.username.value ?: ""
        val currentAuthMode = viewModel.authMode.value ?: AuthMode.PASSWORD

        val dialogView = layoutInflater.inflate(R.layout.dialog_credentials, null)
        val usernameInput = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.usernameInput)
        val passwordInput = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.passwordInput)
        val authModeSpinner = dialogView.findViewById<android.widget.Spinner>(R.id.authModeSpinner)
        val loadKeyButton = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.loadKeyButton)

        usernameInput.setText(savedUsername)

        val authModes = arrayOf(getString(R.string.password_mode), getString(R.string.key_mode))
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, authModes)
        authModeSpinner.adapter = adapter
        authModeSpinner.setSelection(currentAuthMode.ordinal)

        loadKeyButton.isVisible = authModeSpinner.selectedItemPosition == 1
        loadKeyButton.setOnClickListener {
            filePickerLauncher.launch("*/*")
        }

        authModeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                loadKeyButton.isVisible = position == 1
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings)
            .setView(dialogView)
            .setPositiveButton(R.string.execute_button) { _, _ ->
                val username = usernameInput.text?.toString() ?: ""
                val password = passwordInput.text?.toString()
                val selectedMode = if (authModeSpinner.selectedItemPosition == 0) AuthMode.PASSWORD else AuthMode.PRIVATE_KEY

                viewModel.setAuthMode(selectedMode)
                viewModel.setUsername(username)
                viewModel.executeCommand(username, password)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showErrorDialog(error: SshError) {
        val (title, message) = when (error) {
            is SshError.NetworkUnreachable -> Pair(
                getString(R.string.error_network),
                error.message
            )
            is SshError.AuthenticationFailed -> Pair(
                getString(R.string.error_auth),
                error.message
            )
            is SshError.Timeout -> Pair(
                getString(R.string.error_timeout),
                error.message
            )
            is SshError.IoError -> Pair(
                getString(R.string.error_io),
                error.message
            )
            is SshError.Unknown -> Pair(
                getString(R.string.error_unknown),
                error.message
            )
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                viewModel.dismissError()
            }
            .setOnDismissListener {
                viewModel.dismissError()
            }
            .show()
    }

    private fun showPermissionDeniedSnackbar() {
        Snackbar.make(
            binding.root,
            R.string.permission_required,
            Snackbar.LENGTH_LONG
        ).setAction(R.string.grant_permission) {
            requestInternetPermission()
        }.show()
    }

    private fun showSnackbar(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun hasInternetPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.INTERNET
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestInternetPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            permissionLauncher.launch(Manifest.permission.INTERNET)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                showSettingsDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showSettingsDialog() {
        val currentMode = viewModel.authMode.value ?: AuthMode.PASSWORD
        val items = arrayOf(
            getString(R.string.password_mode),
            getString(R.string.key_mode)
        )

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.auth_mode)
            .setSingleChoiceItems(items, currentMode.ordinal) { dialog, which ->
                viewModel.setAuthMode(if (which == 0) AuthMode.PASSWORD else AuthMode.PRIVATE_KEY)
                if (which == 1) {
                    filePickerLauncher.launch("*/*")
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.disconnect()
    }
}
