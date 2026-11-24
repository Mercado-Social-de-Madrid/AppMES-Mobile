package net.mercadosocial.moneda.features.profile.domain

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val LINE_LENGTH = 76

/**
 * [bytes] in standard Base64 exactly as the legacy app sent the profile image (Android `Base64.DEFAULT`): lines of 76
 * characters, each ending in `\n`, the last one too; empty input gives an empty string (design D3).
 */
@OptIn(ExperimentalEncodingApi::class)
fun legacyBase64(bytes: ByteArray): String {
    val plain = Base64.Default.encode(bytes)
    if (plain.isEmpty()) return ""
    return plain.chunked(LINE_LENGTH).joinToString(separator = "\n", postfix = "\n")
}
