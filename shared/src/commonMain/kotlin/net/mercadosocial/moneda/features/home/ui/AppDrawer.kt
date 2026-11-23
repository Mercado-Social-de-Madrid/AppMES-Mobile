package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.about_app
import mes_mobile_app.shared.generated.resources.change_social_market
import mes_mobile_app.shared.generated.resources.contact
import mes_mobile_app.shared.generated.resources.email
import mes_mobile_app.shared.generated.resources.enter
import mes_mobile_app.shared.generated.resources.social_market
import mes_mobile_app.shared.generated.resources.web
import mes_mobile_app.shared.generated.resources.whats_new
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.shared.ui.SocialProfilesRow
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.already_have_account
import mes_mobile_app.shared.generated.resources.dont_have_account
import mes_mobile_app.shared.generated.resources.go_to_profile
import mes_mobile_app.shared.generated.resources.guest_account_info_format
import mes_mobile_app.shared.generated.resources.logout
import mes_mobile_app.shared.generated.resources.mes_format
import mes_mobile_app.shared.generated.resources.register
import mes_mobile_app.shared.generated.resources.user_avatar
import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.util.formatDate
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.DrawerDefaults
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.ic_drawer_email
import mes_mobile_app.shared.generated.resources.ic_drawer_social_market
import mes_mobile_app.shared.generated.resources.ic_drawer_web
import mes_mobile_app.shared.generated.resources.ic_gallery_right
import mes_mobile_app.shared.generated.resources.ic_legacy_swap
import mes_mobile_app.shared.generated.resources.ic_legacy_whats_new
import mes_mobile_app.shared.generated.resources.img_drawer_avatar
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.theme.MesColors
import org.jetbrains.compose.resources.DrawableResource

/** Callbacks of the drawer items; the screen closes the drawer before running them. */
data class DrawerActions(
    val onLoginClick: () -> Unit = {},
    val onRegisterClick: () -> Unit = {},
    val onProfileClick: () -> Unit = {},
    val onLogoutClick: () -> Unit = {},
    val onOpenLink: (String) -> Unit = {},
    val onEmailClick: (String) -> Unit = {},
    val onChangeNodeClick: () -> Unit = {},
    val onWhatsNewClick: () -> Unit = {},
)

/** Legacy `NavigationView` defaults: items and section titles in the system font, 14 sp medium. */
private val DrawerItemText = Color(0xDE000000)        // 87 % black
private val DrawerIconAndTitle = Color(0x8A000000)    // 54 % black
private val DrawerMenuBackground = Color(0xFFFAFAFA)

/**
 * The node menu (legacy `activity_main` drawer: `view_header_menu.xml` + `navigation_drawer.xml`, the social
 * profiles, and the version pinned at the bottom). Stateless. It opens below the home toolbar (design D3), so it
 * has no status-bar inset; the version sits below the scrolling part and never covers an item (design D9).
 */
@Composable
fun AppDrawer(model: DrawerModel, actions: DrawerActions, modifier: Modifier = Modifier) {
    ModalDrawerSheet(
        modifier = modifier.width(280.dp),                 // `NavigationView`'s maximum width
        drawerShape = RectangleShape,
        drawerContainerColor = Color.White,
        windowInsets = DrawerDefaults.windowInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start),
    ) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (model.showAccountHeader) {
                AccountHeader(account = model.account, nodeName = model.nodeName, actions = actions)
            }
            Column(modifier = Modifier.fillMaxWidth().background(DrawerMenuBackground).padding(vertical = 8.dp)) {
                model.infoPageUrl?.let { url ->
                    DrawerItem(stringResource(Res.string.social_market, model.nodeName), Res.drawable.ic_drawer_social_market) {
                        actions.onOpenLink(url)
                    }
                }
                DrawerItem(stringResource(Res.string.change_social_market), Res.drawable.ic_legacy_swap, actions.onChangeNodeClick)

                if (model.showContact) {
                    SectionTitle(stringResource(Res.string.contact))
                    model.contactEmail?.let { email ->
                        DrawerItem(stringResource(Res.string.email), Res.drawable.ic_drawer_email) { actions.onEmailClick(email) }
                    }
                    model.webpageLink?.let { url ->
                        DrawerItem(stringResource(Res.string.web), Res.drawable.ic_drawer_web) { actions.onOpenLink(url) }
                    }
                }

                SectionTitle(stringResource(Res.string.about_app))
                DrawerItem(stringResource(Res.string.whats_new), Res.drawable.ic_legacy_whats_new, actions.onWhatsNewClick)
            }
            if (model.socialProfiles.isNotEmpty()) {
                SocialProfilesRow(
                    model.socialProfiles,
                    onClick = { actions.onOpenLink(it.url) },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 20.dp),
                )
            }
        }
        Text(
            text = model.appVersion,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
        )
    }
}

/**
 * Legacy `view_header_menu`: orange, the white avatar on the left. Logged out, "Ya tengo cuenta" / "Entrar" and
 * "No tengo cuenta" / "Registrarse"; logged in, the name, the Social Market, the guest notice and an arrow, and the
 * whole header opens the profile. Texts in dark purple instead of the legacy white (design D9: contrast).
 */
@Composable
private fun AccountHeader(account: Account?, nodeName: String, actions: DrawerActions) {
    val profileLabel = stringResource(Res.string.go_to_profile)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MesColors.OrangeMes)
            .then(if (account != null) Modifier.clickable(onClickLabel = profileLabel, role = Role.Button, onClick = actions.onProfileClick) else Modifier)
            .padding(15.dp)
            .testTag(ACCOUNT_HEADER_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderAvatar(account?.avatarUrl)
        Spacer(Modifier.width(10.dp))
        if (account == null) LoggedOutHeader(actions, Modifier.weight(1f)) else LoggedInHeader(account, nodeName, actions, Modifier.weight(1f))
    }
}

@Composable
private fun HeaderAvatar(avatarUrl: String?) {
    val avatar = painterResource(Res.drawable.img_drawer_avatar)
    val avatarModifier = Modifier.size(if (avatarUrl == null) 100.dp else 90.dp).clip(CircleShape)
    if (avatarUrl == null) {
        // Legacy `ic_avatar_2` tinted white.
        Image(painter = avatar, contentDescription = null, colorFilter = ColorFilter.tint(Color.White), modifier = avatarModifier)
    } else {
        AsyncImage(
            model = avatarUrl,
            contentDescription = stringResource(Res.string.user_avatar),
            placeholder = avatar,
            error = avatar,
            contentScale = ContentScale.Crop,
            modifier = avatarModifier,
        )
    }
}

/** Legacy `view_enter_buttons`. */
@Composable
private fun LoggedOutHeader(actions: DrawerActions, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(Res.string.already_have_account), style = MaterialTheme.typography.bodyMedium, color = MesColors.OnOrangeReadable)
        Spacer(Modifier.height(5.dp))
        MesButton(stringResource(Res.string.enter), onClick = actions.onLoginClick, minWidth = 0.dp, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Text(stringResource(Res.string.dont_have_account), style = MaterialTheme.typography.bodyMedium, color = MesColors.OnOrangeReadable)
        Spacer(Modifier.height(5.dp))
        MesButton(stringResource(Res.string.register), onClick = actions.onRegisterClick, minWidth = 0.dp, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Legacy `view_user_info` (the username and the profile button are hidden there too). "Cerrar sesión" is a
 * temporary link, styled as the legacy `btn_logout`, until U9 brings the profile and its logout button.
 */
@Composable
private fun LoggedInHeader(account: Account, nodeName: String, actions: DrawerActions, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(account.displayName, style = MaterialTheme.typography.titleMedium, color = MesColors.OnOrangeReadable)
            Spacer(Modifier.height(5.dp))
            Text(stringResource(Res.string.mes_format, nodeName), style = MaterialTheme.typography.bodyMedium, color = MesColors.OnOrangeReadable)
            account.guestUntil?.let { until ->
                Spacer(Modifier.height(5.dp))
                Text(
                    stringResource(Res.string.guest_account_info_format, formatDate(until)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,                  // design D9: bold, the legacy yellow had 1.87:1
                    color = MesColors.OnOrangeReadable,
                )
            }
            Text(
                text = stringResource(Res.string.logout),
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                color = MesColors.OnOrangeReadable,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 10.dp)
                    .clickable(role = Role.Button, onClick = actions.onLogoutClick)
                    .padding(5.dp),
            )
        }
        Image(
            painter = painterResource(Res.drawable.ic_gallery_right),
            contentDescription = null,
            modifier = Modifier.width(30.dp),
            contentScale = ContentScale.FillWidth,
        )
    }
}

@Composable
private fun DrawerItem(label: String, icon: DrawableResource, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = DrawerIconAndTitle, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(32.dp))
        Text(label, fontFamily = FontFamily.Default, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = DrawerItemText)
    }
}

@Composable
private fun SectionTitle(text: String) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MesColors.Separator)
    Text(
        text = text,
        fontFamily = FontFamily.Default,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = DrawerIconAndTitle,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** The drawer's account header (UI tests tap it to open the profile). */
const val ACCOUNT_HEADER_TAG = "drawer_account_header"

@Preview
@Composable
private fun AppDrawerFullPreview() {
    AppTheme {
        AppDrawer(
            model = DrawerModel(
                nodeName = "Madrid", showAccountHeader = true, infoPageUrl = "https://example.org/info",
                contactEmail = "info@example.org", webpageLink = "https://example.org",
                socialProfiles = listOf(SocialProfile("Youtube", "https://example.org/y", null)), appVersion = "5.0.0",
            ),
            actions = DrawerActions(),
        )
    }
}

@Preview
@Composable
private fun AppDrawerMinimalPreview() {
    AppTheme {
        AppDrawer(
            model = DrawerModel(
                nodeName = "Murcia", showAccountHeader = false, infoPageUrl = null,
                contactEmail = null, webpageLink = null, socialProfiles = emptyList(), appVersion = "5.0.0",
            ),
            actions = DrawerActions(),
        )
    }
}

@Preview
@Composable
private fun AppDrawerLoggedInPreview() {
    AppTheme {
        AppDrawer(
            model = DrawerModel(
                nodeName = "Madrid", showAccountHeader = true, infoPageUrl = null, contactEmail = null, webpageLink = null,
                socialProfiles = emptyList(), appVersion = "5.0.0",
                account = Account(
                    type = AccountType.Person, username = "persona@example.org", name = "Persona", surname = "De Prueba",
                    memberId = "1234", avatarUrl = null, guestUntil = LocalDate(2027, 1, 31), isGuestAccount = true,
                ),
            ),
            actions = DrawerActions(),
        )
    }
}

