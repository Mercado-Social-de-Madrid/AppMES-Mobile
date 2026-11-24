package net.mercadosocial.moneda.features.onboarding.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.navigation.Routes
import net.mercadosocial.moneda.shared.navigation.replaceAll

/**
 * The first-launch onboarding (U15). [onCompleted] marks it completed and runs the node change in an app-wide scope
 * (`NavigationViewModel.onIntroDone`); back from the home screen then leaves the app.
 */
fun EntryProviderScope<NavKey>.onboardingEntries(backStack: NavBackStack<NavKey>, onCompleted: (Node) -> Unit) {
    entry<Routes.Onboarding> {
        OnboardingScreen(
            onCompleted = { node ->
                onCompleted(node)
                backStack.replaceAll(listOf(Routes.Home))
            },
        )
    }
}
