package net.mercadosocial.moneda.features.news.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
            snackbarHostState.showSnackbar(text)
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

@Composable
fun NewsDetailContent(news: News, onMoreInfoClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = remember(news.descriptionHtml) { htmlToAnnotatedString(news.descriptionHtml) }
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        if (news.bannerUrl != null) {
            AsyncImage(
                model = news.bannerUrl,
                contentDescription = stringResource(Res.string.news_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(news.title, style = MaterialTheme.typography.headlineSmall)
            Text(news.publishedDateText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.bodyLarge)
            news.moreInfoText?.let { text ->
                Button(onClick = onMoreInfoClick, modifier = Modifier.fillMaxWidth()) { Text(text) }
            }
        }
    }
}

@Preview
@Composable
private fun NewsDetailContentPreview() {
    AppTheme { NewsDetailContent(news = news1, onMoreInfoClick = {}) }
}
