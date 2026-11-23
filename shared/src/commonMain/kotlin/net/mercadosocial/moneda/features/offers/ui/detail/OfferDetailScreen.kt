package net.mercadosocial.moneda.features.offers.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import net.mercadosocial.moneda.shared.ui.legacy.MesTitleBand
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.theme.MesColors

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
            snackbarHostState.showMesSnackbar(text, message.kind)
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

/**
 * Legacy `activity_novelty_detail` for an offer, plus U6's discount lines (design D6 of `ui-legacy-parity`): on the
 * green gradient, the opaque title band, the image (it opens full screen), the validity and the entity centred, the
 * discount, and the description. The entity is a purple underlined link (design D9: the legacy plain text gave no
 * hint it opens the entity).
 */
@Composable
fun OfferDetailContent(
    offer: Offer,
    actions: OfferDetailActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.greenGradientBackground().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MesTitleBand(offer.displayTitle)
        offer.bannerUrl?.let { url ->
            val defaultImage = painterResource(Res.drawable.img_default_offer)
            AsyncImage(
                model = url,
                contentDescription = stringResource(Res.string.novelty_image),
                placeholder = defaultImage,
                error = defaultImage,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { actions.onBannerClick(url) },
            )
        }
        offer.endDate?.let {
            CenteredText(stringResource(Res.string.valid_until, formatDate(it)), Modifier.padding(top = 15.dp))
        }
        val providerId = offer.providerId
        val providerName = offer.providerName
        if (providerId != null && providerName != null) {
            Text(
                providerName,
                style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.Underline),
                color = MesColors.Purple,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 15.dp)
                    .clickable(role = Role.Button) { actions.onEntityClick(providerId) }
                    .padding(horizontal = 15.dp, vertical = 4.dp),
            )
        }
        offer.discountPercentText?.let { CenteredText(stringResource(Res.string.offer_discount_x, it), Modifier.padding(top = 10.dp)) }
        offer.discountedPriceText?.let { CenteredText(stringResource(Res.string.offer_discounted_price_x, it), Modifier.padding(top = 10.dp)) }
        offer.descriptionHtml?.let {
            HtmlText(
                it,
                actions.onOpenLink,
                Modifier.fillMaxWidth().padding(top = 10.dp).padding(15.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun CenteredText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = modifier.padding(horizontal = 15.dp))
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
