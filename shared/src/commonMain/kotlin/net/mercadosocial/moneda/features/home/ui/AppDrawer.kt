package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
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
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the drawer items; the screen closes the drawer before running them. */
data class DrawerActions(
    val onLoginClick: () -> Unit = {},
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
                AccountHeader(onLoginClick = actions.onLoginClick)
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
                SocialProfiles(model.socialProfiles, onClick = { actions.onOpenLink(it.url) })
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
private fun AccountHeader(onLoginClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
            Button(
                onClick = onLoginClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onPrimary,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) { Text(stringResource(Res.string.enter)) }
        }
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

@Composable
private fun SocialProfiles(profiles: List<SocialProfile>, onClick: (SocialProfile) -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        profiles.forEach { profile ->
            IconButton(onClick = { onClick(profile) }) {
                // A profile without a logo, or whose logo fails to load, still shows something to tap.
                val placeholder = rememberVectorPainter(Icons.Filled.Share)
                AsyncImage(
                    model = profile.logoUrl,
                    contentDescription = profile.name,
                    fallback = placeholder,
                    error = placeholder,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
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
