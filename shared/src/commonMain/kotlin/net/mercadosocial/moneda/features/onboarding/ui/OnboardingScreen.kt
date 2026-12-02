package net.mercadosocial.moneda.features.onboarding.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.ic_intro_0
import mes_mobile_app.shared.generated.resources.ic_intro_1
import mes_mobile_app.shared.generated.resources.ic_intro_2
import mes_mobile_app.shared.generated.resources.ic_intro_3
import mes_mobile_app.shared.generated.resources.ic_intro_4
import mes_mobile_app.shared.generated.resources.ic_intro_5
import mes_mobile_app.shared.generated.resources.ic_intro_next
import mes_mobile_app.shared.generated.resources.img_logo_mes
import mes_mobile_app.shared.generated.resources.logo_mes
import mes_mobile_app.shared.generated.resources.next_intro_screen
import mes_mobile_app.shared.generated.resources.text_intro_0
import mes_mobile_app.shared.generated.resources.text_intro_1
import mes_mobile_app.shared.generated.resources.text_intro_2
import mes_mobile_app.shared.generated.resources.text_intro_3
import mes_mobile_app.shared.generated.resources.text_intro_4
import mes_mobile_app.shared.generated.resources.text_intro_5
import mes_mobile_app.shared.generated.resources.title_intro_0
import mes_mobile_app.shared.generated.resources.title_intro_1
import mes_mobile_app.shared.generated.resources.title_intro_2
import mes_mobile_app.shared.generated.resources.title_intro_3
import mes_mobile_app.shared.generated.resources.title_intro_4
import mes_mobile_app.shared.generated.resources.title_intro_5
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.ui.IntroStartPage
import net.mercadosocial.moneda.features.nodes.ui.NodeChoiceMessages
import net.mercadosocial.moneda.features.nodes.ui.NodeConfirmedEffect
import net.mercadosocial.moneda.features.nodes.ui.NodeSelectionViewModel
import net.mercadosocial.moneda.shared.ui.AppBackHandler
import net.mercadosocial.moneda.shared.ui.legacy.MesSnackbarHost
import net.mercadosocial.moneda.shared.ui.legacy.StatusBarStrip
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/** Six slides, then the node page (legacy `IntroPagerAdapter.NUM_INTRO_SCREENS`). */
const val ONBOARDING_PAGE_COUNT = 7
private const val LAST_PAGE = ONBOARDING_PAGE_COUNT - 1

/** The page the back action goes to, or null to let it leave the app (first slide; design D5, a recorded fix). */
fun onboardingBackTarget(page: Int): Int? = if (page > 0) page - 1 else null

/** The MES logo shows on every slide but the first, never on the node page (legacy `onPageSelected`). */
fun onboardingShowsLogo(page: Int): Boolean = page in 1 until LAST_PAGE

private class IntroSlide(val title: StringResource, val text: StringResource, val image: DrawableResource)

/** Legacy `intro.xml` and `ic_intro_N` (`IntroItemFragment`). */
private val slides = listOf(
    IntroSlide(Res.string.title_intro_0, Res.string.text_intro_0, Res.drawable.ic_intro_0),
    IntroSlide(Res.string.title_intro_1, Res.string.text_intro_1, Res.drawable.ic_intro_1),
    IntroSlide(Res.string.title_intro_2, Res.string.text_intro_2, Res.drawable.ic_intro_2),
    IntroSlide(Res.string.title_intro_3, Res.string.text_intro_3, Res.drawable.ic_intro_3),
    IntroSlide(Res.string.title_intro_4, Res.string.text_intro_4, Res.drawable.ic_intro_4),
    IntroSlide(Res.string.title_intro_5, Res.string.text_intro_5, Res.drawable.ic_intro_5),
)

/**
 * The first-launch onboarding (U15; legacy `IntroActivity`): six slides and the node page, shown until
 * "¡Comenzar!" confirms a node ([onCompleted]). The last page is the node selection's [IntroStartPage], with its
 * ViewModel. The current page is screen state ([rememberPagerState]), not ViewModel state (design D1).
 */
@Composable
fun OnboardingScreen(
    viewModel: NodeSelectionViewModel = koinViewModel(),
    onCompleted: (Node) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NodeConfirmedEffect(viewModel, onCompleted)
    OnboardingContent(
        pagerState = rememberPagerState { ONBOARDING_PAGE_COUNT },
        nodeState = state,
        onNodeTapped = viewModel::onNodeTapped,
        onStartClick = viewModel::onStartClick,
        onRetry = viewModel::onRetry,
        onMessageShown = viewModel::onMessageShown,
    )
}

/**
 * Stateless [OnboardingScreen] (legacy `activity_intro`): the pager on the green gradient, the logo 60 dp from the
 * top and the round "next" button 60 dp from the bottom, both over the pager. Back goes to the previous page.
 */
@Composable
fun OnboardingContent(
    pagerState: PagerState,
    nodeState: NodeSelectionViewModel.UiState,
    onNodeTapped: (Node) -> Unit,
    onStartClick: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    NodeChoiceMessages(nodeState.messages, snackbarHostState, onMessageShown)
    val backTarget = onboardingBackTarget(pagerState.currentPage)
    AppBackHandler(enabled = backTarget != null) {
        backTarget?.let { scope.launch { pagerState.animateScrollToPage(it) } }
    }

    Box(modifier = Modifier.fillMaxSize().greenGradientBackground()) {
        Column(modifier = Modifier.fillMaxSize()) {
            StatusBarStrip()        // the legacy status bar, and room for its white icons
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            ) {
                if (onboardingShowsLogo(pagerState.currentPage)) {
                    Image(
                        painter = painterResource(Res.drawable.img_logo_mes),
                        contentDescription = stringResource(Res.string.logo_mes),
                        // 60 dp high as the legacy ImageView; the xhdpi PNG is 576 × 199 px.
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp).height(60.dp).width((60f * 576f / 199f).dp),
                    )
                }
                var pageWidthPx by remember { mutableIntStateOf(0) }
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize().onSizeChanged { pageWidthPx = it.width },
                ) { page ->
                    if (page == LAST_PAGE) {
                        IntroStartPage(
                            state = nodeState,
                            onNodeTapped = onNodeTapped,
                            onStartClick = onStartClick,
                            onRetry = onRetry,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        IntroSlidePage(
                            slide = slides[page],
                            // Legacy `IntroTransformer`: the card stays in place and cross-fades while its page moves.
                            cardModifier = Modifier.graphicsLayer {
                                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                translationX = offset * pageWidthPx
                                alpha = 1f - abs(offset).coerceIn(0f, 1f)
                            },
                        )
                    }
                }
                if (pagerState.currentPage < LAST_PAGE) {
                    IntroNextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp),
                    )
                }
            }
        }
        MesSnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        )
    }
}

/**
 * Legacy `fragment_intro_item`, centred, 10 dp lower: the white card (200 dp, `bg_oval_white`, 30 dp padding) with
 * the purple title (17 sp) and, 30 dp below, the text (15 sp); then the image, 40 dp up over the card's bottom.
 */
@Composable
private fun IntroSlidePage(slide: IntroSlide, cardModifier: Modifier) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .width(200.dp)
                    .then(cardModifier)
                    .background(Color.White, RoundedCornerShape(150.dp))
                    .padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The vertical paddings are the rest of Android's font padding (`includeFontPadding`), measured on the
                // phone: without them the title is 4 dp and the text 3 dp shorter, and the centred card moves.
                Text(
                    stringResource(slide.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MesColors.Purple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
                Text(
                    stringResource(slide.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 30.dp).padding(vertical = 1.5.dp),
                )
            }
            Image(
                painter = painterResource(slide.image),
                contentDescription = null,                       // decorative (legacy `@null`)
                contentScale = ContentScale.Fit,
                // The legacy view: 160 dp high, as wide as the 205 px hdpi PNG (137 dp); the image fits inside it.
                modifier = Modifier
                    .overlapAbove(40.dp)
                    .size(width = (205f / 1.5f).dp, height = 160.dp),
            )
        }
    }
}

/** Draws the element [amount] higher and takes that much less height (legacy `layout_marginTop="-40dp"`). */
private fun Modifier.overlapAbove(amount: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

/** Legacy `btn_intro_next`: a 40 dp green circle (`green_dark` pressed) with the purple arrow, 8 dp padding. */
@Composable
private fun IntroNextButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val label = stringResource(Res.string.next_intro_screen)
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (pressed) MesColors.GreenDark else MesColors.Green)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.ic_intro_next),
            contentDescription = null, // the button carries the label
            colorFilter = ColorFilter.tint(MesColors.Purple),
            modifier = Modifier.padding(8.dp).size(24.dp),
        )
    }
}

@Preview
@Composable
private fun OnboardingSlidePreview() {
    AppTheme {
        OnboardingContent(
            pagerState = rememberPagerState(initialPage = 1) { ONBOARDING_PAGE_COUNT },
            nodeState = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2)),
            onNodeTapped = {},
            onStartClick = {},
            onRetry = {},
            onMessageShown = {},
        )
    }
}

@Preview
@Composable
private fun OnboardingLastPagePreview() {
    AppTheme {
        OnboardingContent(
            pagerState = rememberPagerState(initialPage = LAST_PAGE) { ONBOARDING_PAGE_COUNT },
            nodeState = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id),
            onNodeTapped = {},
            onStartClick = {},
            onRetry = {},
            onMessageShown = {},
        )
    }
}
