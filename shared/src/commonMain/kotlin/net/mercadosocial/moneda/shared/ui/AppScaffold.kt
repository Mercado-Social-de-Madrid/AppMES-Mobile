package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.style.TextOverflow
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.open_menu
import org.jetbrains.compose.resources.stringResource
import net.mercadosocial.moneda.shared.ui.legacy.LegacyToolbarHeight
import net.mercadosocial.moneda.shared.ui.legacy.MesSnackbarHost
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import net.mercadosocial.moneda.shared.ui.legacy.StatusBarStrip

/**
 * `Scaffold` + top app bar (title, back or menu button, actions) + snackbar host. [onBack] wins over [onMenu].
 * A screen shown inside another scaffold (a home tab above the bottom bar) passes [contentWindowInsets]
 * without the bottom side, so the navigation-bar inset is not applied twice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                StatusBarStrip()
                TopAppBar(
                    // The legacy title starts at 72 dp after a navigation icon (`contentInsetStartWithNavigation`).
                    title = { Box(if (onBack != null || onMenu != null) Modifier.padding(start = 16.dp) else Modifier) { title() } },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                            }
                        } else if (onMenu != null) {
                            IconButton(onClick = onMenu) {
                                Icon(Icons.Filled.Menu, contentDescription = stringResource(Res.string.open_menu))
                            }
                        }
                    },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    expandedHeight = LegacyToolbarHeight,
                    windowInsets = TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal),
                )
            }
        },
        snackbarHost = { MesSnackbarHost(snackbarHostState) },
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}

@Composable
fun TopBarTitle(text: String) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
