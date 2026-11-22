package net.mercadosocial.moneda.features.highlighted.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import mes_mobile_app.shared.generated.resources.img_default_offer
import mes_mobile_app.shared.generated.resources.news_image
import mes_mobile_app.shared.generated.resources.no_novelties
import mes_mobile_app.shared.generated.resources.novelty_image
import mes_mobile_app.shared.generated.resources.offer
import mes_mobile_app.shared.generated.resources.valid_until
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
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

/** The home screen's "Highlighted" tab (legacy `NoveltiesFragment`): current offers and news, newest first. */
@Composable
fun HighlightedScreen(
    viewModel: HighlightedViewModel = koinViewModel(),
    onNewsClick: (News) -> Unit,
    onOfferClick: (Offer) -> Unit,
    onMenu: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.highlighted)) },
        onMenu = onMenu,
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        HighlightedContent(
            state = state,
            onRetry = viewModel::onRetry,
            onNewsClick = onNewsClick,
            onOfferClick = onOfferClick,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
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
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.key }) { item ->
            when (item) {
                is HighlightedItem.NewsItem -> NewsItem(news = item.news, onClick = { onNewsClick(item.news) })
                is HighlightedItem.OfferItem -> OfferItem(offer = item.offer, onClick = { onOfferClick(item.offer) })
            }
        }
    }
}

/** Moved unchanged from the U0 news list. */
@Composable
fun NewsItem(news: News, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        if (news.bannerUrl != null) {
            AsyncImage(
                model = news.bannerUrl,
                contentDescription = stringResource(Res.string.news_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(news.title, style = MaterialTheme.typography.titleMedium)
            Text(news.publishedDateText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(news.shortDescription, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Legacy `row_novelty` for an offer: image, "Offer" label, title, entity and validity (design D7). */
@Composable
fun OfferItem(offer: Offer, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val defaultImage = painterResource(Res.drawable.img_default_offer)
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = offer.bannerUrl,
                contentDescription = stringResource(Res.string.novelty_image),
                placeholder = defaultImage,
                error = defaultImage,
                fallback = defaultImage,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        stringResource(Res.string.offer),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(offer.displayTitle, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                // Without a title the entity's name is already the title: not repeated (spec `highlighted`).
                if (offer.title != null) {
                    offer.providerName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                offer.endDate?.let {
                    Text(
                        stringResource(Res.string.valid_until, formatDate(it)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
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
