package net.mercadosocial.moneda

import androidx.compose.ui.window.ComposeUIViewController
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import net.mercadosocial.moneda.shared.navigation.DeepLinkHolder
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi

fun MainViewController() = ComposeUIViewController { App() }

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
