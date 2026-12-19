package com.hanoibus.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.data.repository.AuthResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val fullName: String = "",
    val emailOrPhone: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val authSucceeded: Boolean = false
)

/**
 * Pure Kotlin validators shared between AuthViewModel and unit tests.
 */
object AuthValidator {
    fun validateLogin(emailOrPhone: String, password: String): String? {
        if (emailOrPhone.trim().isEmpty() || password.isEmpty()) {
            return "Vui lòng nhập đầy đủ thông tin đăng nhập"
        }
        return null
    }

    fun validateRegister(fullName: String, emailOrPhone: String, password: String): String? {
        if (fullName.trim().isEmpty()) {
            return "Vui lòng nhập họ và tên"
        }
        val identifier = emailOrPhone.trim()
        if (identifier.isEmpty()) {
            return "Vui lòng nhập email hoặc số điện thoại"
        }
        val looksLikeEmail = identifier.contains("@") && identifier.contains(".")
        val looksLikePhone = identifier.all { it.isDigit() || it == '+' } && identifier.count { it.isDigit() } >= 9
        if (!looksLikeEmail && !looksLikePhone) {
            return "Email hoặc số điện thoại chưa đúng định dạng"
        }
        if (password.length < 6) {
            return "Mật khẩu phải có ít nhất 6 ký tự"
        }
        return null
    }
}

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun switchMode(mode: AuthMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, errorMessage = null) }
    }

    fun onEmailOrPhoneChange(value: String) {
        _uiState.update { it.copy(emailOrPhone = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = when (state.mode) {
            AuthMode.LOGIN -> AuthValidator.validateLogin(state.emailOrPhone, state.password)
            AuthMode.REGISTER -> AuthValidator.validateRegister(state.fullName, state.emailOrPhone, state.password)
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = when (state.mode) {
                AuthMode.LOGIN -> authRepository.login(state.emailOrPhone, state.password)
                AuthMode.REGISTER -> authRepository.register(state.fullName, state.emailOrPhone, state.password)
            }
            when (result) {
                is AuthResult.Success -> {
                    sessionManager.saveSession(result.user.userId)
                    _uiState.update { it.copy(isLoading = false, authSucceeded = true, errorMessage = null) }
                }
                is AuthResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun loginAsDemo() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val demoUser = authRepository.getDemoUser()
            if (demoUser != null) {
                sessionManager.saveSession(demoUser.userId)
                _uiState.update { it.copy(isLoading = false, authSucceeded = true) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Dữ liệu tài khoản demo đang được khởi tạo, vui lòng thử lại sau giây lát."
                    )
                }
            }
        }
    }

    fun consumeAuthSuccess() {
        _uiState.update { it.copy(authSucceeded = false) }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, sessionManager) as T
        }
    }
}
