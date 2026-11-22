package net.mercadosocial.moneda.features.offers.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.img_default_offer
import mes_mobile_app.shared.generated.resources.novelty_image
import mes_mobile_app.shared.generated.resources.offer
import mes_mobile_app.shared.generated.resources.offer_discount_x
import mes_mobile_app.shared.generated.resources.offer_discounted_price_x
import mes_mobile_app.shared.generated.resources.offer_not_available
import mes_mobile_app.shared.generated.resources.valid_until
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.HtmlText
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.formatDate
import net.mercadosocial.moneda.util.preview_demo_data.offer1
import net.mercadosocial.moneda.util.preview_demo_data.offerMinimal
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** What the user can do on the offer detail. */
data class OfferDetailActions(
    val onBannerClick: (bannerUrl: String) -> Unit = {},
    val onEntityClick: (providerId: String) -> Unit = {},
    /** Links inside the description. */
    val onOpenLink: (uri: String) -> Unit = {},
)

/** The offer detail (legacy `NoveltyDetailActivity`, offer part), read from the stored offer (spec `offers`). */
@Composable
fun OfferDetailScreen(
    viewModel: OfferDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
    onOpenBanner: (bannerUrl: String) -> Unit,
    onOpenEntity: (providerId: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.offer)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        OfferDetailBody(
            state = state,
            actions = OfferDetailActions(
                onBannerClick = onOpenBanner,
                onEntityClick = onOpenEntity,
                onOpenLink = { uri -> if (!uriHandler.tryOpenUri(uri)) viewModel.onLinkNotOpened() },
            ),
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

/** Stateless: loading, "not available" (spec `offers`, "Offer removed while open") or the offer. */
@Composable
fun OfferDetailBody(
    state: OfferDetailViewModel.UiState,
    actions: OfferDetailActions,
    modifier: Modifier = Modifier,
) {
    val offer = state.offer
    when {
        state.loading -> LoadingIndicator(enabled = true, modifier = modifier)
        offer == null -> UnknownErrorView(message = stringResource(Res.string.offer_not_available), modifier = modifier)
        else -> OfferDetailContent(offer = offer, actions = actions, modifier = modifier)
    }
}

/** Stateless; the legacy layout plus the discount (design D6). */
@Composable
fun OfferDetailContent(
    offer: Offer,
    actions: OfferDetailActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        offer.bannerUrl?.let { url ->
            val defaultImage = painterResource(Res.drawable.img_default_offer)
            AsyncImage(
                model = url,
                contentDescription = stringResource(Res.string.novelty_image),
                placeholder = defaultImage,
                error = defaultImage,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(220.dp).clickable { actions.onBannerClick(url) },
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(offer.displayTitle, style = MaterialTheme.typography.headlineSmall)
            val providerId = offer.providerId
            val providerName = offer.providerName
            if (providerId != null && providerName != null) {
                TextButton(onClick = { actions.onEntityClick(providerId) }) {
                    Text(providerName, style = MaterialTheme.typography.titleMedium)
                }
            }
            offer.endDate?.let {
                Text(
                    stringResource(Res.string.valid_until, formatDate(it)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            offer.discountPercentText?.let {
                Text(stringResource(Res.string.offer_discount_x, it), style = MaterialTheme.typography.titleMedium)
            }
            offer.discountedPriceText?.let {
                Text(stringResource(Res.string.offer_discounted_price_x, it), style = MaterialTheme.typography.titleMedium)
            }
            offer.descriptionHtml?.let { HtmlText(it, actions.onOpenLink) }
        }
    }
}

@Preview
@Composable
private fun OfferDetailPreview() {
    AppTheme { OfferDetailContent(offer = offer1, actions = OfferDetailActions()) }
}

@Preview
@Composable
private fun OfferDetailMinimalPreview() {
    AppTheme { OfferDetailContent(offer = offerMinimal, actions = OfferDetailActions()) }
}

@Preview
@Composable
private fun OfferNotAvailablePreview() {
    AppTheme { OfferDetailBody(state = OfferDetailViewModel.UiState(), actions = OfferDetailActions()) }
}
