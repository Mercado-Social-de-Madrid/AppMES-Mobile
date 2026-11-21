package net.mercadosocial.moneda.features.home.ui

import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.changes_4_7_4
import mes_mobile_app.shared.generated.resources.changes_4_8_0
import org.jetbrains.compose.resources.StringResource

/** One version's "What's new" notes (legacy `VersionChangesUtil.versionChanges`). */
data class VersionNotes(
    val versionCode: Long,
    val versionName: String,
    val notes: StringResource,
)

/** Every version that has notes, newest first. Add an entry (and its es + eu strings) per release with notes. */
val versionNotes: List<VersionNotes> = listOf(
    VersionNotes(versionCode = 1002, versionName = "4.8.0", notes = Res.string.changes_4_8_0),
    VersionNotes(versionCode = 474, versionName = "4.7.4", notes = Res.string.changes_4_7_4),
)
