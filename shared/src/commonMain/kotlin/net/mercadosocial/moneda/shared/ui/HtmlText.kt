package net.mercadosocial.moneda.shared.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.LinkAnnotation
import be.digitalia.compose.htmlconverter.htmlToAnnotatedString

/** API HTML, formatted; its links go through [onOpenLink] so a link no app can open shows a message. */
@Composable
fun HtmlText(
    html: String,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,     // legacy TextBase
) {
    val currentOnOpenLink by rememberUpdatedState(onOpenLink)
    val text = remember(html) {
        htmlToAnnotatedString(html, linkInteractionListener = { link -> (link as? LinkAnnotation.Url)?.let { currentOnOpenLink(it.url) } })
    }
    Text(text, style = style, modifier = modifier)
}
