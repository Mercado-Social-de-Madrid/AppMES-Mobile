package net.mercadosocial.moneda.features.auth.data

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringOrNullFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The logged-in account in Settings (design D2). The session token is not here: it is in `SecureStorage`. */
@OptIn(ExperimentalSettingsApi::class)
class SessionCacheDS(
    private val settings: ObservableSettings,
    private val json: Json,
) {
    companion object {
        const val SESSION_ACCOUNT = "session_account"
    }

    val account: Flow<StoredAccount?> = settings.getStringOrNullFlow(SESSION_ACCOUNT).map { it?.let(::decode) }

    fun getAccount(): StoredAccount? = settings.getStringOrNull(SESSION_ACCOUNT)?.let(::decode)

    fun setAccount(value: StoredAccount) {
        settings.putString(SESSION_ACCOUNT, json.encodeToString(StoredAccount.serializer(), value))
    }

    fun clear() = settings.remove(SESSION_ACCOUNT)

    private fun decode(raw: String): StoredAccount? = try {
        json.decodeFromString(StoredAccount.serializer(), raw)
    } catch (e: SerializationException) {
        Logger.w(e) { "Discarding unreadable $SESSION_ACCOUNT" }
        null
    } catch (e: IllegalArgumentException) {
        Logger.w(e) { "Discarding unreadable $SESSION_ACCOUNT" }
        null
    }
}
