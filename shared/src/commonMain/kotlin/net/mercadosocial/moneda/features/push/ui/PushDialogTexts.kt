package net.mercadosocial.moneda.features.push.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.mes_news
import mes_mobile_app.shared.generated.resources.new_offer
import mes_mobile_app.shared.generated.resources.new_offer_by
import mes_mobile_app.shared.generated.resources.see_full_news
import mes_mobile_app.shared.generated.resources.see_full_offer
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushType
import org.jetbrains.compose.resources.StringResource

/** The push dialog's texts (spec "Push received with the app open"); [titleArg] fills [title]'s `%1$s` when set. */
data class PushDialogTexts(
    val title: StringResource,
    val titleArg: String?,
    val seeFull: StringResource,
    val message: AnnotatedString,
)

/**
 * Legacy `BaseActivity.showNoveltyDialog`: "Noticia del MES" / "Nueva oferta de <entity>" / "Nueva oferta", and the
 * message `mes_news_message_format` (`<b>%s</b><p>%s`): the push title in bold, a paragraph break, the message.
 */
fun pushDialogTexts(push: PushMessage): PushDialogTexts {
    val (title, titleArg, seeFull) = when (push.target.type) {
        PushType.News -> Triple(Res.string.mes_news, null, Res.string.see_full_news)
        PushType.Offer ->
            if (push.entityName != null) Triple(Res.string.new_offer_by, push.entityName, Res.string.see_full_offer)
            else Triple(Res.string.new_offer, null, Res.string.see_full_offer)
    }
    val message = buildAnnotatedString {
        push.title?.let { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(it) } }
        if (push.title != null && push.message != null) append("\n\n")
        push.message?.let { append(it) }
    }
    return PushDialogTexts(title, titleArg, seeFull, message)
}
