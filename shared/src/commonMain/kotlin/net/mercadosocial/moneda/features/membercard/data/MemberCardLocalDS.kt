package net.mercadosocial.moneda.features.membercard.data

import com.russhwolf.settings.ObservableSettings

/** Whether the member card's intro dialog was dismissed on this device (legacy `member_card_intro_seen`). */
class MemberCardLocalDS(private val settings: ObservableSettings) {
    companion object {
        const val INTRO_SEEN = "member_card_intro_seen"
    }

    fun isIntroSeen(): Boolean = settings.getBoolean(INTRO_SEEN, false)

    fun setIntroSeen() = settings.putBoolean(INTRO_SEEN, true)
}
