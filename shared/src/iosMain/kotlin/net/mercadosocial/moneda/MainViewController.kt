package net.mercadosocial.moneda

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import net.mercadosocial.moneda.shared.navigation.DeepLinkHolder
import net.mercadosocial.moneda.util.IosLanguageProvider
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

/**
 * The app's view controller. A language change made in the app (design D5) rebuilds the whole composition under
 * `key`, so the resources are read again in the new language: Compose resources remember their environment by
 * `Locale.current`, which nothing observes. ViewModels live in the view controller's store, outside `key`, so
 * `NavigationViewModel` and its sync survive; the back stack restarts at its start route (the home screen, where the
 * language dialog is).
 */
fun MainViewController() = ComposeUIViewController {
    val languageProvider = remember { KoinPlatform.getKoin().get<IosLanguageProvider>() }
    val language by languageProvider.language.collectAsState()
    key(language) { App() }
}

/** Called once from `iOSApp.init()`, before any view is created. */
@OptIn(ExperimentalNativeApi::class)
fun initKoinIos() {
    val isDebug = kotlin.native.Platform.isDebugBinary   // not our `Platform` interface
    Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
    initKoin(AppConfig(isDebug = isDebug))
}

/** Called from SwiftUI `.onOpenURL` (Universal Links). */
fun handleDeepLink(url: String) {
    KoinPlatform.getKoin().get<DeepLinkHolder>().onDeepLink(url)
}
