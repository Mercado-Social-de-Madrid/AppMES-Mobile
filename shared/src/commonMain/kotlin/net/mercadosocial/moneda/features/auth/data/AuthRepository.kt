package net.mercadosocial.moneda.features.auth.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.SessionHolder
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.auth.domain.Account

/**
 * The member session (spec `session`): the token in [SessionHolder] (`SecureStorage`) is the source of truth for
 * "logged in"; the account in [SessionCacheDS] is shown only while the token exists (design D2, D5).
 */
class AuthRepository(
    private val authRemoteDS: AuthRemoteDS,
    private val sessionCacheDS: SessionCacheDS,
    private val sessionHolder: SessionHolder,
    private val apiEndpoint: ApiEndpoint,
) {

    /** The logged-in account; null when logged out, or when an account is stored without its token. */
    val account: Flow<Account?> =
        combine(sessionHolder.authToken, sessionCacheDS.account) { token, stored ->
            if (token == null) null else stored?.toDomainAccount(apiEndpoint.mediaUrl)
        }

    private val _justLoggedIn = MutableStateFlow(false)

    /**
     * True after a login until the home screen has greeted the user ("Welcome!"). The login screen leaves the back
     * stack on success, so the greeting is shown by the home screen, whichever entry it is.
     */
    val justLoggedIn: StateFlow<Boolean> = _justLoggedIn.asStateFlow()

    fun onWelcomeShown() {
        _justLoggedIn.value = false
    }

    fun isLoggedIn(): Boolean = sessionHolder.authToken.value != null && sessionCacheDS.getAccount() != null

    /** The logged-in account now (null without a token), for one-shot decisions such as who may check a member. */
    fun currentAccount(): Account? =
        if (sessionHolder.authToken.value == null) null else sessionCacheDS.getAccount()?.toDomainAccount(apiEndpoint.mediaUrl)

    /** Stores the session on success: the account first, then the token, so no token is ever seen without its account. */
    suspend fun login(username: String, password: String): ApiResult<Account> =
        when (val result = authRemoteDS.login(username, password)) {
            is ApiResult.Success -> {
                val data = result.data.data
                val token = data?.apiKey?.takeIf { it.isNotBlank() }
                val stored = data?.toStoredAccount(username)
                if (result.data.success && token != null && stored != null) {
                    storeSession(token, stored)
                    _justLoggedIn.value = true
                    ApiResult.Success(stored.toDomainAccount(apiEndpoint.mediaUrl))
                } else {
                    Logger.e { "login answered without a session (success=${result.data.success})" }
                    ApiResult.UnexpectedError(IllegalStateException("Login answered without a session"))
                }
            }
            is ApiResult.Failure -> result
        }

    suspend fun resetPassword(email: String): ApiResult<Unit> =
        authRemoteDS.resetPassword(email).onFailure { Logger.w { "resetPassword failed: $it" } }

    /**
     * Refreshes the stored account from `consumer/` or `provider/` (legacy `updateProfileStatus`). A failure keeps the
     * stored account; a 401 ends the session through the client (`SessionHolder.onSessionExpired`).
     */
    suspend fun refreshAccount(): ApiResult<Unit> {
        val stored = sessionCacheDS.getAccount()
        if (stored == null || sessionHolder.authToken.value == null) return ApiResult.Success(Unit)
        val profile = if (stored.type == StoredAccount.TYPE_ENTITY) authRemoteDS.getEntityProfile() else authRemoteDS.getPersonProfile()
        return profile
            .onSuccess { response ->
                // Not if the session ended while the request was in flight (logout, node change, expiry).
                if (sessionHolder.authToken.value != null && sessionCacheDS.getAccount() != null) {
                    sessionCacheDS.setAccount(stored.withProfile(response))
                }
            }
            .onFailure { Logger.w { "refreshAccount failed: $it" } }
            .map { }
    }

    /**
     * The current session's token, only to recognise the same session later ([setProfileImage]); never sent or stored
     * by callers. Null when logged out.
     */
    fun sessionToken(): String? = sessionHolder.authToken.value

    /**
     * Stores [path] (as the server sent it) as the account's profile image, only while the session is still the one
     * whose token is [whileToken]: an upload that ends after a logout, a node change, an expiry or another login is not
     * stored (U9 design D1). Returns whether it was stored.
     */
    fun setProfileImage(path: String, whileToken: String): Boolean {
        if (sessionHolder.authToken.value != whileToken) return false
        val stored = sessionCacheDS.getAccount() ?: return false
        sessionCacheDS.setAccount(stored.copy(profileImage = path))
        return true
    }

    /** Also used by the legacy session migration (design D8). */
    fun storeSession(token: String, account: StoredAccount) {
        sessionCacheDS.setAccount(account)
        sessionHolder.setAuthToken(token)
    }

    fun logout() {
        sessionHolder.setAuthToken(null)
        sessionCacheDS.clear()
    }

    /** After an expiry, whose token the client already removed. */
    fun clearAccount() = sessionCacheDS.clear()

    /** An account without its token (restored from a backup, which never holds `SecureStorage`) counts as logged out. */
    fun clearOrphanAccount() {
        if (sessionHolder.authToken.value == null && sessionCacheDS.getAccount() != null) {
            Logger.i { "Clearing a stored account without its token" }
            sessionCacheDS.clear()
        }
    }
}
