package net.mercadosocial.moneda.features.membercard.data

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MemberCardLocalDSTest {

    @Test
    fun introIsUnseenUntilMarked() {
        val settings = MapSettings()
        val localDS = MemberCardLocalDS(settings)
        assertFalse(localDS.isIntroSeen())

        localDS.setIntroSeen()
        assertTrue(localDS.isIntroSeen())
        assertTrue(MemberCardLocalDS(settings).isIntroSeen())                    // kept in Settings
        assertTrue(settings.getBoolean(MemberCardLocalDS.INTRO_SEEN, false))
    }
}
