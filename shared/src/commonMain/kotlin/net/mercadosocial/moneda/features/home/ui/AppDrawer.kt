package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.about_app
import mes_mobile_app.shared.generated.resources.change_social_market
import mes_mobile_app.shared.generated.resources.contact
import mes_mobile_app.shared.generated.resources.email
import mes_mobile_app.shared.generated.resources.enter
import mes_mobile_app.shared.generated.resources.social_market
import mes_mobile_app.shared.generated.resources.version_x
import mes_mobile_app.shared.generated.resources.web
import mes_mobile_app.shared.generated.resources.whats_new
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.shared.ui.SocialProfilesRow
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.already_have_account
import mes_mobile_app.shared.generated.resources.dont_have_account
import mes_mobile_app.shared.generated.resources.go_to_profile
import mes_mobile_app.shared.generated.resources.guest_account_info_format
import mes_mobile_app.shared.generated.resources.img_default_avatar
import mes_mobile_app.shared.generated.resources.logout
import mes_mobile_app.shared.generated.resources.mes_format
import mes_mobile_app.shared.generated.resources.register
import mes_mobile_app.shared.generated.resources.user_avatar
import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.util.formatDate
import org.jetbrains.compose.resources.painterResource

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

/** The node menu (legacy `navigation_drawer.xml` + `view_header_menu.xml`). Stateless. */
@Composable
fun AppDrawer(model: DrawerModel, actions: DrawerActions, modifier: Modifier = Modifier) {
    ModalDrawerSheet(modifier = modifier) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            if (model.showAccountHeader) {
                AccountHeader(account = model.account, nodeName = model.nodeName, actions = actions)
            } else {
                Spacer(Modifier.height(12.dp))
            }
            model.infoPageUrl?.let { url ->
                DrawerItem(stringResource(Res.string.social_market, model.nodeName), Icons.Filled.Info) { actions.onOpenLink(url) }
            }
            DrawerItem(stringResource(Res.string.change_social_market), Icons.Filled.Place, actions.onChangeNodeClick)

            if (model.showContact) {
                SectionTitle(stringResource(Res.string.contact))
                model.contactEmail?.let { email ->
                    DrawerItem(stringResource(Res.string.email), Icons.Filled.Email) { actions.onEmailClick(email) }
                }
                model.webpageLink?.let { url ->
                    DrawerItem(stringResource(Res.string.web), Icons.Filled.Home) { actions.onOpenLink(url) }
                }
            }
            if (model.socialProfiles.isNotEmpty()) {
                SocialProfilesRow(
                    model.socialProfiles,
                    onClick = { actions.onOpenLink(it.url) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }

            SectionTitle(stringResource(Res.string.about_app))
            DrawerItem(stringResource(Res.string.whats_new), Icons.Filled.Star, actions.onWhatsNewClick)
            Text(
                text = stringResource(Res.string.version_x, model.appVersion),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun AccountHeader(account: Account?, nodeName: String, actions: DrawerActions) {
    Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (account == null) LoggedOutHeader(actions) else LoggedInHeader(account, nodeName, actions)
        }
    }
}

/** Legacy `view_enter_buttons`. */
@Composable
private fun LoggedOutHeader(actions: DrawerActions) {
    val buttonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.onPrimary,
        contentColor = MaterialTheme.colorScheme.primary,
    )
    Text(stringResource(Res.string.already_have_account), style = MaterialTheme.typography.labelLarge)
    Button(onClick = actions.onLoginClick, colors = buttonColors) { Text(stringResource(Res.string.enter)) }
    Text(stringResource(Res.string.dont_have_account), style = MaterialTheme.typography.labelLarge)
    Button(onClick = actions.onRegisterClick, colors = buttonColors) { Text(stringResource(Res.string.register)) }
}

/** Legacy `view_user_info`: avatar, name, username, the Social Market, the guest notice, profile and logout. */
@Composable
private fun LoggedInHeader(account: Account, nodeName: String, actions: DrawerActions) {
    val avatar = painterResource(Res.drawable.img_default_avatar)
    val avatarModifier = Modifier.size(64.dp).clip(CircleShape)
    if (account.avatarUrl == null) {
        // The default avatar is black: tinted like the header's text, as the legacy app did (white).
        Image(
            painter = avatar,
            contentDescription = stringResource(Res.string.user_avatar),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary),
            modifier = avatarModifier,
        )
    } else {
        AsyncImage(
            model = account.avatarUrl,
            contentDescription = stringResource(Res.string.user_avatar),
            placeholder = avatar,
            error = avatar,
            contentScale = ContentScale.Crop,
            modifier = avatarModifier,
        )
    }
    Text(account.displayName, style = MaterialTheme.typography.titleMedium)
    Text(account.username, style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(Res.string.mes_format, nodeName), style = MaterialTheme.typography.bodyMedium)
    account.guestUntil?.let { until ->
        Text(stringResource(Res.string.guest_account_info_format, formatDate(until)), style = MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = actions.onProfileClick,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
        ) { Text(stringResource(Res.string.go_to_profile)) }
        OutlinedButton(
            onClick = actions.onLogoutClick,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
        ) { Text(stringResource(Res.string.logout)) }
    }
}

@Composable
private fun DrawerItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = { Icon(icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun SectionTitle(text: String) {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
    )
}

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

