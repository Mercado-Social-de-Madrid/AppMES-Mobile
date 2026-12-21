package net.mercadosocial.moneda.features.highlighted.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.highlighted
import mes_mobile_app.shared.generated.resources.no_novelties
import mes_mobile_app.shared.generated.resources.offer
import mes_mobile_app.shared.generated.resources.valid_until
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.formatDate
import net.mercadosocial.moneda.util.preview_demo_data.news1
import net.mercadosocial.moneda.util.preview_demo_data.news2
import net.mercadosocial.moneda.util.preview_demo_data.offer1
import net.mercadosocial.moneda.util.preview_demo_data.offerMinimal
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import mes_mobile_app.shared.generated.resources.img_mes_progress
import mes_mobile_app.shared.generated.resources.img_offer_solid
import mes_mobile_app.shared.generated.resources.published
import net.mercadosocial.moneda.theme.MesColors

/** The home screen's "Highlighted" tab (legacy `NoveltiesFragment`): current offers and news, newest first. */
@Composable
fun HighlightedScreen(
    viewModel: HighlightedViewModel = koinViewModel(),
    onNewsClick: (News) -> Unit,
    onOfferClick: (Offer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The toolbar is the home screen's (design D3).
    HighlightedContent(
        state = state,
        onRetry = viewModel::onRetry,
        onNewsClick = onNewsClick,
        onOfferClick = onOfferClick,
        modifier = modifier,
    )
}

/** Stateless: the list states of spec `highlighted` ("Highlighted list states"). */
@Composable
fun HighlightedContent(
    state: HighlightedViewModel.UiState,
    onRetry: () -> Unit,
    onNewsClick: (News) -> Unit,
    onOfferClick: (Offer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    when {
        state.loading -> LoadingIndicator(enabled = true, modifier = modifier)
        error != null -> UnknownErrorView(message = error.asString(), modifier = modifier, onRetry = onRetry)
        state.isEmpty -> UnknownErrorView(message = stringResource(Res.string.no_novelties), modifier = modifier)
        else -> HighlightedList(items = state.items, onNewsClick = onNewsClick, onOfferClick = onOfferClick, modifier = modifier)
    }
}

@Composable
fun HighlightedList(
    items: List<HighlightedItem>,
    onNewsClick: (News) -> Unit,
    onOfferClick: (Offer) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 3.dp),
    ) {
        items(items, key = { it.key }) { item ->
            when (item) {
                is HighlightedItem.NewsItem -> NewsItem(news = item.news, onClick = { onNewsClick(item.news) })
                is HighlightedItem.OfferItem -> OfferItem(offer = item.offer, onClick = { onOfferClick(item.offer) })
            }
        }
    }
}

/**
 * Legacy `row_novelty` for a news item (design D6 of `ui-legacy-parity`): on `purple_extra_light`, which tells news
 * apart from offers; the banner (or the default news image) on the left, the title, and "Publicada: …" on the right.
 * No short description (the detail shows the full text).
 */
@Composable
fun NewsItem(news: News, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NoveltyRow(
        imageUrl = news.bannerUrl,
        defaultImage = painterResource(Res.drawable.img_mes_progress),
        title = news.title,
        subtitle = null,
        date = news.publishedDate?.let { stringResource(Res.string.published, formatDate(it)) },
        background = MesColors.PurpleExtraLight,
        onClick = onClick,
        modifier = modifier,
    )
}

/** Legacy `row_novelty` for an offer: the image (or `ic_offer_solid`), the title, the entity in grey, the validity. */
@Composable
fun OfferItem(offer: Offer, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NoveltyRow(
        imageUrl = offer.bannerUrl,
        defaultImage = painterResource(Res.drawable.img_offer_solid),
        title = offer.displayTitle,
        // Without a title the entity's name is already the title: not repeated (spec `highlighted`).
        subtitle = offer.providerName.takeIf { offer.title != null },
        date = offer.endDate?.let { stringResource(Res.string.valid_until, formatDate(it)) },
        background = Color.Transparent,
        onClick = onClick,
        modifier = modifier,
    )
}

/** Legacy `row_novelty`: padding 5, 2 dp apart, 5 dp corners; an 80 dp square image, then the texts. */
/** Test tag of a row's image, which is decorative (the row reads the title) and has no description. */
const val HIGHLIGHTED_ROW_IMAGE_TAG = "highlighted_row_image"

@Composable
private fun NoveltyRow(
    imageUrl: String?,
    defaultImage: Painter,
    title: String,
    subtitle: String?,
    date: String?,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(5.dp),
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null, // the row reads the title
            placeholder = defaultImage,
            error = defaultImage,
            fallback = defaultImage,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(80.dp).testTag(HIGHLIGHTED_ROW_IMAGE_TAG),
        )
        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 5.dp),
            )
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MesColors.GreyReadable) }
            date?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HighlightedListPreview() {
    AppTheme {
        HighlightedList(
            items = listOf(
                HighlightedItem.OfferItem(offer1),
                HighlightedItem.NewsItem(news1),
                HighlightedItem.NewsItem(news2),
                HighlightedItem.OfferItem(offerMinimal),
            ),
            onNewsClick = {},
            onOfferClick = {},
        )
    }
}

@Preview
@Composable
private fun HighlightedEmptyPreview() {
    AppTheme {
        HighlightedContent(state = HighlightedViewModel.UiState(), onRetry = {}, onNewsClick = {}, onOfferClick = {})
    }
}
