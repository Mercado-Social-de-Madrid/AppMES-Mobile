package net.mercadosocial.moneda

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import net.mercadosocial.moneda.shared.navigation.Navigation
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.rememberAppUriHandler

@Composable
fun App() {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context).components { add(KtorNetworkFetcherFactory()) }.build()
    }
    AppTheme {
        // Web links open in the in-app browser everywhere (see rememberAppUriHandler).
        CompositionLocalProvider(LocalUriHandler provides rememberAppUriHandler()) { Navigation() }
    }
}
