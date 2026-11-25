package net.mercadosocial.moneda.features.push.domain

import kotlinx.serialization.Serializable

/** What a push announces: the server's data `type` (`helpers/fcm.py`). Serializable: it is part of a route. */
@Serializable
enum class PushType(val wireName: String) {
    News("news"),
    Offer("offers"),
}

/** The item a push opens: its type and id (legacy `model/Notification`). */
data class PushTarget(val type: PushType, val id: String)

/** A push as the app shows it (spec "Push contents"). [entityName] is the offer's entity (`proveedora`). */
data class PushMessage(
    val target: PushTarget,
    val title: String?,
    val message: String?,
    val entityName: String?,
)

/**
 * Reads a push. [data] is the platform payload (Android extras or `RemoteMessage.data`, iOS `userInfo`), whose values
 * may be of any type, so they are read as text. [title] / [body] come from the notification block; a data-only push
 * carries `title` / `message` in its data instead. Returns null for an unknown `type` or a missing `id`: such a push
 * is ignored (the caller logs it).
 */
fun parsePush(data: Map<String, Any?>, title: String?, body: String?): PushMessage? {
    fun text(key: String): String? = data[key]?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    val typeName = text("type")
    val type = PushType.entries.firstOrNull { it.wireName == typeName } ?: return null
    val id = text("id") ?: return null
    return PushMessage(
        target = PushTarget(type, id),
        title = title?.takeIf { it.isNotBlank() } ?: text("title"),
        message = body?.takeIf { it.isNotBlank() } ?: text("message"),
        entityName = text("proveedora"),
    )
}
