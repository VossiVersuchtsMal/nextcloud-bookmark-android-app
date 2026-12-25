package io.github.vossiversuchtsmal.bkmrks.ui.screens.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import io.github.vossiversuchtsmal.bkmrks.auth.LoginException
import io.github.vossiversuchtsmal.bkmrks.network.CertificateTrust
import io.github.vossiversuchtsmal.bkmrks.network.ServerCertificate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Message that is translated when it is shown. */
data class LoginError(@StringRes val message: Int, val detail: String = "")

data class LoginUiState(
    val serverUrl: String  = "",
    val isLoading: Boolean = false,
    val isPolling: Boolean = false,
    val loginUrl: String?  = null,
    val loggedIn: Boolean  = false,
    val error: LoginError? = null,
    /** Not trusted by Android; the user has to decide. */
    val certificate: ServerCertificate? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val certificateTrust: CertificateTrust,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onServerUrlChanged(url: String) {
        _uiState.update { it.copy(serverUrl = url, error = null) }
    }

    fun startLoginFlow() {
        val url = _uiState.value.serverUrl.trim()
        if (url.isBlank()) return
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            authManager.initiateLoginFlow(url).fold(
                onSuccess = { init ->
                    _uiState.update { it.copy(isLoading = false, isPolling = true, loginUrl = init.loginUrl) }
                    authManager.pollLoginFlow(init.pollEndpoint, init.token).fold(
                        onSuccess = { _uiState.update { it.copy(loggedIn = true, isPolling = false) } },
                        onFailure = { e -> _uiState.update { it.copy(isPolling = false, error = e.toLoginError()) } },
                    )
                },
                onFailure = { e ->
                    val certificate = certificateTrust.inspect(e, authManager.normaliseUrl(url))
                    _uiState.update {
                        it.copy(
                            isLoading   = false,
                            certificate = certificate,
                            error       = if (certificate == null) e.toLoginError() else null,
                        )
                    }
                },
            )
        }
    }

    fun trustCertificate() {
        val certificate = _uiState.value.certificate ?: return
        certificateTrust.trust(certificate)
        _uiState.update { it.copy(certificate = null) }
        startLoginFlow()
    }

    fun declineCertificate() {
        _uiState.update { it.copy(certificate = null, error = LoginError(R.string.error_certificate)) }
    }

    private fun Throwable.toLoginError() =
        if (this is LoginException) LoginError(messageRes, detail)
        else LoginError(R.string.error_connection, message ?: javaClass.simpleName)
}
