package net.mercadosocial.moneda.features.push.ui

import androidx.compose.ui.text.font.FontWeight
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.mes_news
import mes_mobile_app.shared.generated.resources.new_offer
import mes_mobile_app.shared.generated.resources.new_offer_by
import mes_mobile_app.shared.generated.resources.see_full_news
import mes_mobile_app.shared.generated.resources.see_full_offer
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Legacy `BaseActivity.showNoveltyDialog` and `mes_news_message_format` (`<b>%s</b><p>%s`). */
class PushDialogTextsTest {

    private val news = PushMessage(PushTarget(PushType.News, "96"), "Feria de la ESS", "El sábado en Matadero", null)
    private val offer = PushMessage(PushTarget(PushType.Offer, "42"), "2x1 en pan", "Solo este mes", "La Panadera")

    @Test
    fun aNewsPushIsAMesNews() {
        val texts = pushDialogTexts(news)

        assertEquals(Res.string.mes_news, texts.title)
        assertNull(texts.titleArg)
        assertEquals(Res.string.see_full_news, texts.seeFull)
    }

    @Test
    fun anOfferPushNamesItsEntity() {
        val texts = pushDialogTexts(offer)

        assertEquals(Res.string.new_offer_by, texts.title)
        assertEquals("La Panadera", texts.titleArg)
        assertEquals(Res.string.see_full_offer, texts.seeFull)
    }

    @Test
    fun anOfferPushWithoutEntityIsANewOffer() {
        val texts = pushDialogTexts(offer.copy(entityName = null))

        assertEquals(Res.string.new_offer, texts.title)
        assertNull(texts.titleArg)
    }

    @Test
    fun theMessageIsTheBoldTitleAParagraphBreakAndTheMessage() {
        val message = pushDialogTexts(offer).message

        assertEquals("2x1 en pan\n\nSolo este mes", message.text)
        val bold = message.spanStyles.single()
        assertEquals(FontWeight.Bold, bold.item.fontWeight)
        assertEquals(0 until "2x1 en pan".length, bold.start until bold.end)
    }

    @Test
    fun aMissingTitleOrMessageLeavesOnlyTheOther() {
        val noTitle = pushDialogTexts(news.copy(title = null)).message
        assertEquals("El sábado en Matadero", noTitle.text)
        assertTrue(noTitle.spanStyles.isEmpty())

        val noMessage = pushDialogTexts(news.copy(message = null)).message
        assertEquals("Feria de la ESS", noMessage.text)
        assertEquals(FontWeight.Bold, noMessage.spanStyles.single().item.fontWeight)

        assertEquals("", pushDialogTexts(news.copy(title = null, message = null)).message.text)
    }
}
