package net.mercadosocial.moneda.features.auth.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.auth.ui.login.LoginScreen
import net.mercadosocial.moneda.features.auth.ui.register.RegisterScreen
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.go_to_profile
import net.mercadosocial.moneda.shared.navigation.Routes
import net.mercadosocial.moneda.shared.navigation.replaceAll
import net.mercadosocial.moneda.shared.ui.ComingSoonScreen
import org.jetbrains.compose.resources.stringResource

/** Login (from the drawer, or alone after a session expiry) and registration. */
fun EntryProviderScope<NavKey>.authEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.Login> {
        LoginScreen(
            onBack = if (backStack.size > 1) ({ backStack.removeLastOrNull() }) else null,
            // `Routes.Home` is a data object, so an existing home entry is kept, on the tab it was on (from the member
            // card, the card); after an expiry the home starts on Entities. Back from it leaves the app, as after the
            // legacy `startActivity(Main)`.
            onLoggedIn = { backStack.replaceAll(listOf(Routes.Home)) },
            onRegisterClick = { backStack.add(Routes.Register) },
        )
    }
    entry<Routes.Register> {
        RegisterScreen(onBack = { backStack.removeLastOrNull() })
    }
    // "My profile": the profile unit (U9) is not migrated yet.
    entry<Routes.Profile> {
        ComingSoonScreen(title = stringResource(Res.string.go_to_profile), onBack = { backStack.removeLastOrNull() })
    }
}
