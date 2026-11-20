package net.mercadosocial.moneda.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.mercadosocial.moneda.util.SecureStorage

/**
 * Session values the HttpClient needs. Depends only on [SecureStorage], which avoids the
 * HttpClient → AuthRepository → AuthRemoteDS → HttpClient cycle. The stored token is read at creation,
 * so the first request after a cold start is already authenticated.
 */
class SessionHolder(private val secureStorage: SecureStorage) {

    companion object {
        const val AUTH_TOKEN = "auth_token"
    }

    private val _authToken = MutableStateFlow(secureStorage.getString(AUTH_TOKEN))
    val authToken: StateFlow<String?> = _authToken.asStateFlow()

    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    fun setAuthToken(token: String?) {
        if (token == null) secureStorage.remove(AUTH_TOKEN) else secureStorage.putString(AUTH_TOKEN, token)
        _authToken.value = token
        if (token != null) _sessionExpired.value = false
    }

    /** Called by the HttpClient on a 401 to an authenticated request. The API has no refresh tokens. */
    fun onSessionExpired() {
        setAuthToken(null)
        _sessionExpired.value = true
    }
}
