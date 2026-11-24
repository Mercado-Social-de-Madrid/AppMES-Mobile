package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `member-check`, "Member check entry points": the two buttons and their descriptions (design D5). */
@OptIn(ExperimentalTestApi::class)
class MemberCheckTopBarActionsUiTest {

    @Test
    fun bothButtonsSayWhatTheyDo() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent { AppTheme { Row { MemberCheckTopBarActions(onScanClick = { clicks += "scan" }, onMemberIdClick = { clicks += "id" }) } } }

        onNodeWithContentDescription("Comprobar socia").performClick()
        onNodeWithContentDescription("Introduce número de socia").performClick()
        assertEquals(listOf("scan", "id"), clicks)
    }
}
