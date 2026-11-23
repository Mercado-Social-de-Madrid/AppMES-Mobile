package net.mercadosocial.moneda.features.news.ui.detail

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
import be.digitalia.compose.htmlconverter.htmlToAnnotatedString
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.news_image
import mes_mobile_app.shared.generated.resources.news_mes
import mes_mobile_app.shared.generated.resources.news_not_found
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.tryOpenUri
import net.mercadosocial.moneda.util.preview_demo_data.news1
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import mes_mobile_app.shared.generated.resources.published
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.MesTitleBand
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.util.formatDate

@Composable
fun NewsDetailScreen(
    viewModel: NewsDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            is NewsDetailViewModel.UiAction.OpenLink -> if (!uriHandler.tryOpenUri(handled.url)) viewModel.onLinkNotOpened()
            NewsDetailViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showMesSnackbar(text, message.kind)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.news_mes)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        val news = state.news
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            news == null -> UnknownErrorView(message = stringResource(Res.string.news_not_found), modifier = contentModifier)
            else -> NewsDetailContent(news = news, onMoreInfoClick = viewModel::onMoreInfoClick, modifier = contentModifier)
        }
    }
}

/**
 * Legacy `activity_novelty_detail` for a news item (design D6 of `ui-legacy-parity`): on the green gradient, the
 * opaque title band, the banner across the screen, "Publicada: …" centred, the description, and the more-info
 * button.
 */
@Composable
fun NewsDetailContent(news: News, onMoreInfoClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = remember(news.descriptionHtml) { htmlToAnnotatedString(news.descriptionHtml) }
    Column(
        modifier = modifier.greenGradientBackground().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MesTitleBand(news.title)
        if (news.bannerUrl != null) {
            AsyncImage(
                model = news.bannerUrl,
                contentDescription = stringResource(Res.string.news_image),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        news.publishedDate?.let {
            Text(
                stringResource(Res.string.published, formatDate(it)),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 15.dp),
            )
        }
        Text(description, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).padding(15.dp))
        news.moreInfoText?.let { text -> MesButton(text = text, onClick = onMoreInfoClick, modifier = Modifier.padding(15.dp)) }
    }
}

@Preview
@Composable
private fun NewsDetailContentPreview() {
    AppTheme { NewsDetailContent(news = news1, onMoreInfoClick = {}) }
}
