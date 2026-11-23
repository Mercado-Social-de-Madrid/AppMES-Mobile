package net.mercadosocial.moneda.features.membercard.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.accept
import mes_mobile_app.shared.generated.resources.already_have_account
import mes_mobile_app.shared.generated.resources.currently_inactive_member
import mes_mobile_app.shared.generated.resources.dont_have_account
import mes_mobile_app.shared.generated.resources.enter
import mes_mobile_app.shared.generated.resources.error_no_member_data_found
import mes_mobile_app.shared.generated.resources.img_drawer_avatar
import mes_mobile_app.shared.generated.resources.img_logo_mes
import mes_mobile_app.shared.generated.resources.member_card
import mes_mobile_app.shared.generated.resources.member_card_intro_message
import mes_mobile_app.shared.generated.resources.member_card_qr
import mes_mobile_app.shared.generated.resources.member_consumer
import mes_mobile_app.shared.generated.resources.member_entity
import mes_mobile_app.shared.generated.resources.member_intercoop
import mes_mobile_app.shared.generated.resources.member_number
import mes_mobile_app.shared.generated.resources.profile_image
import mes_mobile_app.shared.generated.resources.register
import mes_mobile_app.shared.generated.resources.register_to_use_member_card_text
import net.mercadosocial.moneda.features.membercard.domain.MemberCard
import net.mercadosocial.moneda.features.membercard.domain.MemberType
import net.mercadosocial.moneda.features.membercard.ui.MemberCardViewModel.Content
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.preview_demo_data.demoMemberCard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.max
import kotlin.math.roundToInt

/** The member card tab (legacy `MemberCardFragment`, `fragment_member_card.xml`; spec `member-card`). */
@Composable
fun MemberCardScreen(
    viewModel: MemberCardViewModel = koinViewModel(),
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MemberCardContent(
        state = state,
        actions = MemberCardActions(
            onLoginClick = onLoginClick,
            onRegisterClick = onRegisterClick,
            onProfileClick = onProfileClick,
            onIntroDismissed = viewModel::onIntroDismissed,
        ),
        modifier = modifier,
    )
}

data class MemberCardActions(
    val onLoginClick: () -> Unit = {},
    val onRegisterClick: () -> Unit = {},
    val onProfileClick: () -> Unit = {},
    val onIntroDismissed: () -> Unit = {},
)

/** Stateless: the green frame with the logged-out view or the card, and the intro dialog. */
@Composable
fun MemberCardContent(state: MemberCardViewModel.UiState, actions: MemberCardActions, modifier: Modifier = Modifier) {
    // Legacy root: 15 dp margin, `bg_frame_green` (white, 2 dp green stroke), 20 dp padding, content centred.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(15.dp)
            .background(Color.White)
            .border(2.dp, MesColors.Green)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val viewport = maxHeight
        when (val content = state.content) {
            Content.Loading -> LoadingIndicator(enabled = true)
            Content.LoggedOut -> LoggedOutView(actions, viewport)
            is Content.Card -> CardView(content.card, actions, viewport)
        }
    }
    if (state.showIntro) {
        MesAlertDialog(
            onDismissRequest = actions.onIntroDismissed,
            title = stringResource(Res.string.member_card),
            confirmText = stringResource(Res.string.accept),
            onConfirm = actions.onIntroDismissed,
        ) {
            Text(stringResource(Res.string.member_card_intro_message), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Legacy `view_member_logout`; it scrolls only when it does not fit (large fonts, landscape). */
@Composable
private fun LoggedOutView(actions: MemberCardActions, viewport: Dp) {
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = viewport).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.register_to_use_member_card_text),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(stringResource(Res.string.already_have_account), style = MaterialTheme.typography.bodyMedium, color = Color.Black)
        Spacer(Modifier.height(5.dp))
        MesButton(stringResource(Res.string.enter), onClick = actions.onLoginClick)
        Spacer(Modifier.height(20.dp))
        Text(stringResource(Res.string.dont_have_account), style = MaterialTheme.typography.bodyMedium, color = Color.Black)
        Spacer(Modifier.height(5.dp))
        MesButton(stringResource(Res.string.register), onClick = actions.onRegisterClick)
        Spacer(Modifier.height(20.dp))
    }
}

/** Legacy `view_member_login`. */
@Composable
private fun CardView(card: MemberCard, actions: MemberCardActions, viewport: Dp) {
    Box(Modifier.fillMaxWidth().heightIn(max = viewport).verticalScroll(rememberScrollState())) {
        MemberCardLayout(
            minHeight = viewport,
            header = { MemberHeader(card, actions.onProfileClick) },
            middle = {
                if (!card.isActive) InactiveBanner()
                if (card.qrText == null) {
                    // Spec "Member without a member number": the legacy "no member data" text instead of the QR code.
                    Text(
                        stringResource(Res.string.error_no_member_data_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                }
            },
            qr = {
                card.qrText?.let { qrText ->
                    // A white quiet zone around the code, as the legacy QRGen (ZXing) bitmap had: scanners need it,
                    // and the inactive banner sits right above. 10 % a side is about 4 modules for these URLs
                    // (version 4, 33 modules, measured on the device).
                    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
                        Image(
                            painter = rememberQrCodePainter(qrText),
                            contentDescription = stringResource(Res.string.member_card_qr),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(maxWidth * QR_QUIET_ZONE)
                                .testTag(MEMBER_CARD_QR_TAG)
                                .semantics { memberCardQrText = qrText },
                        )
                    }
                }
            },
            logo = {
                val logo = painterResource(Res.drawable.img_logo_mes)
                Image(
                    painter = logo,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.aspectRatio(logo.intrinsicSize.width / logo.intrinsicSize.height),
                )
            },
        )
    }
}

/**
 * The legacy `LinearLayout` measuring of `view_member_login`: the header and the middle (banner, missing-number text)
 * at their size; the QR code (a square as wide as the card, at least 200 dp) and, 20 dp below, the logo (100 dp high:
 * `img_logo` is 288 × 100 dp) at their natural size when everything fits, otherwise both shrink by the excess in the
 * legacy weights 4 : 1. Centred vertically in [minHeight]; taller only when the QR code reaches its minimum, and then
 * the parent scrolls.
 */
@Composable
private fun MemberCardLayout(
    minHeight: Dp,
    header: @Composable () -> Unit,
    middle: @Composable () -> Unit,
    qr: @Composable () -> Unit,
    logo: @Composable () -> Unit,
) {
    Layout(contents = listOf(header, middle, qr, logo)) { (headerM, middleM, qrM, logoM), constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val headerP = headerM.map { it.measure(loose) }
        val middleP = middleM.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
        val fixed = headerP.sumOf { it.height } + middleP.sumOf { it.height }
        val logoGap = 20.dp.roundToPx()
        val qrMin = 200.dp.roundToPx()
        val qrNatural = if (qrM.isEmpty()) 0 else width
        val logoNatural = 100.dp.roundToPx()
        val available = minHeight.roundToPx()
        val excess = max(0, fixed + qrNatural + logoGap + logoNatural - available)
        val qrSize = if (qrM.isEmpty()) 0 else max(qrMin, qrNatural - (excess * 4f / 5).roundToInt()).coerceAtMost(width)
        val logoHeight = max(0, logoNatural - (excess / 5f).roundToInt())
        val qrP = qrM.map { it.measure(Constraints.fixed(qrSize, qrSize)) }
        val logoP = logoM.map { it.measure(Constraints(maxWidth = width, minHeight = logoHeight, maxHeight = logoHeight)) }
        val total = fixed + qrSize + logoGap + logoHeight
        val height = max(total, available)
        layout(width, height) {
            var y = (height - total) / 2
            fun place(p: androidx.compose.ui.layout.Placeable) {
                p.placeRelative((width - p.width) / 2, y)
                y += p.height
            }
            headerP.forEach(::place)
            middleP.forEach(::place)
            qrP.forEach(::place)
            y += logoGap
            logoP.forEach(::place)
        }
    }
}

/** The avatar (opens the profile) and, 15 dp to its right, the name, the member type and the number. */
@Composable
private fun MemberHeader(card: MemberCard, onProfileClick: () -> Unit) {
    Row(
        modifier = Modifier.padding(bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val label = stringResource(Res.string.profile_image)
        val avatar = painterResource(Res.drawable.img_drawer_avatar)
        // Legacy `img_member_profile`: 90 dp, `CircleTransform`, `ic_avatar_2` as placeholder and error.
        AsyncImage(
            model = card.avatarUrl,
            contentDescription = label,
            placeholder = avatar,
            error = avatar,
            fallback = avatar,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onProfileClick)
                .testTag(MEMBER_CARD_AVATAR_TAG),
        )
        Spacer(Modifier.width(15.dp))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(card.name, style = MaterialTheme.typography.headlineSmall, color = Color.Black)
            Spacer(Modifier.height(5.dp))
            // `TextBase.White` on `orange_mes`: dark purple text instead (contrast, doc 09).
            Text(
                stringResource(card.type.label).lowercase(),
                style = MaterialTheme.typography.bodyMedium,
                color = MesColors.OnOrangeReadable,
                modifier = Modifier.background(MesColors.OrangeMes).padding(5.dp),
            )
            card.memberId?.let { memberId ->
                Spacer(Modifier.height(5.dp))
                // Legacy `grey` (3.95:1 on white): `GreyReadable` (doc 09).
                Text(stringResource(Res.string.member_number, memberId), style = MaterialTheme.typography.bodyLarge, color = MesColors.GreyReadable)
            }
        }
    }
}

/** Legacy `tv_inactive_member`: white text on `red`, here on `RedDark` (contrast, doc 09). */
@Composable
private fun InactiveBanner() {
    Text(
        stringResource(Res.string.currently_inactive_member),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().background(MesColors.RedDark).padding(8.dp),
    )
}

private val MemberType.label: StringResource
    get() = when (this) {
        MemberType.Provider -> Res.string.member_entity
        MemberType.Intercoop -> Res.string.member_intercoop
        MemberType.Consumer -> Res.string.member_consumer
    }

/** The QR code's quiet zone, as a fraction of its square's side. */
private const val QR_QUIET_ZONE = 0.1f

/** UI tests find the QR code and the avatar by these tags as well as by their descriptions. */
const val MEMBER_CARD_QR_TAG = "member_card_qr"
const val MEMBER_CARD_AVATAR_TAG = "member_card_avatar"

/** What the QR code encodes, for UI tests (a custom key: screen readers do not read it). */
val MemberCardQrTextKey = SemanticsPropertyKey<String>("MemberCardQrText")
private var SemanticsPropertyReceiver.memberCardQrText by MemberCardQrTextKey

@Preview
@Composable
private fun MemberCardLoggedOutPreview() {
    AppTheme { MemberCardContent(MemberCardViewModel.UiState(content = Content.LoggedOut), MemberCardActions()) }
}

@Preview
@Composable
private fun MemberCardConsumerPreview() {
    AppTheme { MemberCardContent(MemberCardViewModel.UiState(content = Content.Card(demoMemberCard)), MemberCardActions()) }
}

@Preview
@Composable
private fun MemberCardIntercoopPreview() {
    AppTheme {
        MemberCardContent(MemberCardViewModel.UiState(content = Content.Card(demoMemberCard.copy(type = MemberType.Intercoop))), MemberCardActions())
    }
}

@Preview
@Composable
private fun MemberCardEntityPreview() {
    AppTheme {
        val entity = demoMemberCard.copy(name = "La Comala, S.Coop.Mad.", type = MemberType.Provider)
        MemberCardContent(MemberCardViewModel.UiState(content = Content.Card(entity)), MemberCardActions())
    }
}

@Preview
@Composable
private fun MemberCardInactivePreview() {
    AppTheme { MemberCardContent(MemberCardViewModel.UiState(content = Content.Card(demoMemberCard.copy(isActive = false))), MemberCardActions()) }
}

@Preview
@Composable
private fun MemberCardNoMemberIdPreview() {
    AppTheme {
        val card = demoMemberCard.copy(memberId = null, qrText = null)
        MemberCardContent(MemberCardViewModel.UiState(content = Content.Card(card)), MemberCardActions())
    }
}

@Preview
@Composable
private fun MemberCardIntroPreview() {
    AppTheme { MemberCardContent(MemberCardViewModel.UiState(content = Content.LoggedOut, showIntro = true), MemberCardActions()) }
}
