package net.mercadosocial.moneda.features.entities.ui.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.entity_image
import mes_mobile_app.shared.generated.resources.img_default_banner
import mes_mobile_app.shared.generated.resources.next_photo
import mes_mobile_app.shared.generated.resources.previous_photo
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import mes_mobile_app.shared.generated.resources.ic_gallery_left
import mes_mobile_app.shared.generated.resources.ic_gallery_right
import net.mercadosocial.moneda.theme.MesColors

/** Test tag of the "n / total" label of a gallery pager. */
const val GALLERY_PAGE_LABEL_TAG = "gallery_page_label"

/** Test tag of the default banner shown without photos, which is decorative and has no description. */
const val GALLERY_PLACEHOLDER_TAG = "gallery_placeholder"

/**
 * The detail's gallery (legacy `GalleryPagerFragment`): swipe or use the arrows; tapping a photo opens it full
 * screen. Without photos, the default banner, which opens nothing.
 */
@Composable
fun EntityGalleryPager(photoUrls: List<String>, onPhotoClick: (page: Int) -> Unit, modifier: Modifier = Modifier) {
    val banner = painterResource(Res.drawable.img_default_banner)
    val description = stringResource(Res.string.entity_image)
    if (photoUrls.isEmpty()) {
        // A placeholder without photos, opening nothing: decorative.
        Image(banner, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.fillMaxWidth().height(GALLERY_HEIGHT).testTag(GALLERY_PLACEHOLDER_TAG))
        return
    }
    val pagerState = rememberPagerState { photoUrls.size }
    Box(modifier = modifier.fillMaxWidth().height(GALLERY_HEIGHT).background(Color.White)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            AsyncImage(
                model = photoUrls[page],
                contentDescription = description,
                placeholder = banner,
                error = banner,
                fallback = banner,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clickable { onPhotoClick(page) },
            )
        }
        PagerControls(pagerState)
    }
}

/** The gallery full screen (legacy `GalleryFullScreenActivity`), opened at [startPage]. */
@Composable
fun EntityGalleryScreen(photoUrls: List<String>, startPage: Int, onBack: () -> Unit) {
    val banner = painterResource(Res.drawable.img_default_banner)
    val pagerState = rememberPagerState(initialPage = startPage.coerceIn(0, (photoUrls.size - 1).coerceAtLeast(0))) { photoUrls.size }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { page ->
            AsyncImage(
                model = photoUrls[page],
                contentDescription = stringResource(Res.string.entity_image),
                error = banner,
                fallback = banner,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        PagerControls(pagerState)
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp).background(SCRIM, CircleShape),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back), tint = Color.White)
        }
    }
}

/** Previous / next arrows (hidden at the ends) and the "n / total" label. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PagerControls(pagerState: PagerState) {
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    if (page > 0) {
        GalleryArrow(
            painter = painterResource(Res.drawable.ic_gallery_left),
            description = stringResource(Res.string.previous_photo),
            onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } },
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
    if (page < pagerState.pageCount - 1) {
        GalleryArrow(
            painter = painterResource(Res.drawable.ic_gallery_right),
            description = stringResource(Res.string.next_photo),
            onClick = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
    if (pagerState.pageCount > 1) {
        Text(
            text = "${page + 1} / ${pagerState.pageCount}",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(SCRIM, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .testTag(GALLERY_PAGE_LABEL_TAG),
        )
    }
}

/** Legacy gallery arrow: the `ic_arrow_gallery_*` PNG in a 40 dp `#60000000` circle (48 dp touch target). */
@Composable
private fun GalleryArrow(painter: Painter, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.size(40.dp).background(MesColors.BlackSemitransp, CircleShape).padding(8.dp),
        )
    }
}

private val GALLERY_HEIGHT = 200.dp
private val SCRIM = MesColors.BlackSemitransp

@Preview
@Composable
private fun EntityGalleryPagerPreview() {
    AppTheme { EntityGalleryPager(photoUrls = listOf("a", "b", "c"), onPhotoClick = {}) }
}

@Preview
@Composable
private fun EntityGalleryScreenPreview() {
    AppTheme { EntityGalleryScreen(photoUrls = listOf("a", "b"), startPage = 1, onBack = {}) }
}
