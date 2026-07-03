package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.db.CycleLog
import com.example.repository.MataRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

// --- Cycle Slice State and ViewModel (File 2 equivalence) ---

data class CycleUiState(
    val logs: List<CycleLog> = emptyList(),
    val status: String = "idle", // 'idle' | 'loading' | 'succeeded' | 'failed'
    val error: String? = null
)

class CycleViewModel(private val repository: MataRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CycleUiState())
    val uiState: StateFlow<CycleUiState> = _uiState.asStateFlow()

    init {
        fetchCycleLogs()
    }

    fun fetchCycleLogs() {
        _uiState.value = _uiState.value.copy(status = "loading", error = null)
        viewModelScope.launch {
            try {
                // Async database call wrapped securely to handle locks/corruption
                repository.allCycleLogs.collectLatest { logs ->
                    _uiState.value = CycleUiState(
                        logs = logs,
                        status = "succeeded",
                        error = null
                    )
                }
            } catch (e: Exception) {
                // Strict error handling: rejects with string message, returns empty array instead of null
                _uiState.value = CycleUiState(
                    logs = emptyList(),
                    status = "failed",
                    error = e.message ?: "Failed to fetch cycle logs from sqlite."
                )
            }
        }
    }

    fun saveCycleLog(
        id: String?,
        startDate: String,
        endDate: String,
        cycleLength: Int,
        periodLength: Int,
        symptoms: List<String>
    ) {
        _uiState.value = _uiState.value.copy(status = "loading", error = null)
        viewModelScope.launch {
            try {
                val logId = id ?: UUID.randomUUID().toString()
                val symptomsString = symptoms.joinToString(",")
                val log = CycleLog(
                    id = logId,
                    startDate = startDate,
                    endDate = endDate,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    symptoms = symptomsString,
                    updatedAt = System.currentTimeMillis()
                )

                val result = repository.saveCycleLog(log)
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(status = "succeeded")
                } else {
                    val ex = result.exceptionOrNull()
                    _uiState.value = _uiState.value.copy(
                        status = "failed",
                        error = ex?.message ?: "Failed to write cycle log."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    status = "failed",
                    error = e.message ?: "An unexpected database exception occurred."
                )
            }
        }
    }

    fun deleteCycleLog(id: String) {
        _uiState.value = _uiState.value.copy(status = "loading", error = null)
        viewModelScope.launch {
            try {
                val result = repository.deleteCycleLog(id)
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(status = "succeeded")
                } else {
                    val ex = result.exceptionOrNull()
                    _uiState.value = _uiState.value.copy(
                        status = "failed",
                        error = ex?.message ?: "Failed to delete cycle log."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    status = "failed",
                    error = e.message ?: "An error occurred deleting the cycle log."
                )
            }
        }
    }
}

// --- Auth Slice State and ViewModel (File 3 equivalence) ---

data class AuthUiState(
    val isPremium: Boolean = false,
    val isLocalAuthEnabled: Boolean = false,
    val premiumExpiry: String? = null,
    val status: String = "idle",
    val error: String? = null,
    val isUnlocked: Boolean = false // Privacy Lock Status
)

class AuthViewModel(private val repository: MataRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkPremiumStatus()
    }

    fun checkPremiumStatus() {
        _uiState.value = _uiState.value.copy(status = "loading")
        viewModelScope.launch {
            try {
                // SQLite read for is_premium
                val premiumMeta = repository.getUserMeta("is_premium").getOrNull()
                val isPremium = premiumMeta == "true"

                // SQLite read for premium_expiry
                val premiumExpiry = repository.getUserMeta("premium_expiry").getOrNull()

                // SQLite read for local authentication configuration
                val localAuthMeta = repository.getUserMeta("local_auth_enabled").getOrNull()
                val isLocalAuthEnabled = localAuthMeta == "true"

                _uiState.value = AuthUiState(
                    isPremium = isPremium,
                    isLocalAuthEnabled = isLocalAuthEnabled,
                    premiumExpiry = if (isPremium) premiumExpiry else null,
                    status = "succeeded",
                    isUnlocked = !isLocalAuthEnabled // If security PIN is disabled, automatically unlock
                )
            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    isPremium = false,
                    isLocalAuthEnabled = false,
                    premiumExpiry = null,
                    status = "failed",
                    error = e.message ?: "Failed to check local user configuration.",
                    isUnlocked = true
                )
            }
        }
    }

    fun togglePremiumStatus(enabled: Boolean) {
        viewModelScope.launch {
            try {
                val premiumVal = if (enabled) "true" else "false"
                val expiryVal = if (enabled) "2027-12-31T23:59:59Z" else ""

                repository.saveUserMeta("is_premium", premiumVal)
                repository.saveUserMeta("premium_expiry", expiryVal)

                _uiState.value = _uiState.value.copy(
                    isPremium = enabled,
                    premiumExpiry = if (enabled) expiryVal else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to update subscription status in database."
                )
            }
        }
    }

    fun toggleLocalAuth(enabled: Boolean, passcode: String) {
        viewModelScope.launch {
            try {
                val authVal = if (enabled) "true" else "false"
                repository.saveUserMeta("local_auth_enabled", authVal)
                if (enabled) {
                    repository.saveUserMeta("passcode_pin", passcode)
                }

                _uiState.value = _uiState.value.copy(
                    isLocalAuthEnabled = enabled,
                    isUnlocked = !enabled // Lock immediately if enabled
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to update local auth settings."
                )
            }
        }
    }

    fun verifyPasscode(enteredPin: String): Boolean {
        try {
            var correctPin = ""
            // Run simple query blocking to authenticate
            _uiState.value = _uiState.value.copy(status = "loading")
            viewModelScope.launch {
                correctPin = repository.getUserMeta("passcode_pin").getOrNull() ?: "1234"
                if (enteredPin == correctPin) {
                    _uiState.value = _uiState.value.copy(
                        isUnlocked = true,
                        status = "succeeded",
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isUnlocked = false,
                        status = "failed",
                        error = "Incorrect Passcode PIN"
                    )
                }
            }
            return enteredPin == correctPin
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message)
            return false
        }
    }

    fun lockApp() {
        if (_uiState.value.isLocalAuthEnabled) {
            _uiState.value = _uiState.value.copy(isUnlocked = false)
        }
    }
}

// --- Combined Store / ViewModel Factory (File 4 equivalence) ---

class ViewModelFactory(private val repository: MataRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CycleViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CycleViewModel(repository) as T
        }
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
    }
}
