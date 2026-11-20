package net.mercadosocial.moneda.util

/** Encrypted key-value storage for secrets (session token, member-card credentials). */
interface SecureStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}
