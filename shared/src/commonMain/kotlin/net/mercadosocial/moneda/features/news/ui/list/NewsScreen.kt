package net.mercadosocial.moneda.features.news.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.change_social_market
import mes_mobile_app.shared.generated.resources.news_empty
import mes_mobile_app.shared.generated.resources.news_image
import mes_mobile_app.shared.generated.resources.news_title
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.news1
import net.mercadosocial.moneda.util.preview_demo_data.news2
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewsScreen(
    viewModel: NewsViewModel = koinViewModel(),
    onNewsClick: (News) -> Unit,
    onChangeNodeClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.news_title, state.nodeName)) },
        actions = {
            IconButton(onClick = onChangeNodeClick) {
                Icon(Icons.Filled.LocationOn, contentDescription = stringResource(Res.string.change_social_market))
            }
        },
    ) { padding ->
        val error = state.error
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            error != null -> UnknownErrorView(message = error.asString(), modifier = contentModifier, onRetry = viewModel::onRetry)
            state.isEmpty -> UnknownErrorView(message = stringResource(Res.string.news_empty), modifier = contentModifier)
            else -> NewsList(news = state.news, onNewsClick = onNewsClick, modifier = contentModifier)
        }
    }
}

@Composable
fun NewsList(
    news: List<News>,
    onNewsClick: (News) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(news, key = { it.id }) { item ->
            NewsItem(news = item, onClick = { onNewsClick(item) })
        }
    }
}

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

@Preview
@Composable
private fun NewsListPreview() {
    AppTheme { NewsList(news = listOf(news1, news2), onNewsClick = {}) }
}
