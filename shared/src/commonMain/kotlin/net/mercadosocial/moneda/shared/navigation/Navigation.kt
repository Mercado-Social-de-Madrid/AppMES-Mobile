package net.mercadosocial.moneda.shared.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import net.mercadosocial.moneda.features.membercheck.ui.memberCheckEntries
import net.mercadosocial.moneda.features.auth.ui.authEntries
import net.mercadosocial.moneda.features.entities.ui.entitiesEntries
import net.mercadosocial.moneda.features.home.ui.homeEntries
import net.mercadosocial.moneda.features.news.ui.newsEntries
import net.mercadosocial.moneda.features.offers.ui.offersEntries
import net.mercadosocial.moneda.features.nodes.ui.nodesEntries
import net.mercadosocial.moneda.features.onboarding.ui.onboardingEntries
import net.mercadosocial.moneda.features.profile.ui.profileEntries
import net.mercadosocial.moneda.features.push.ui.pushEntries
import net.mercadosocial.moneda.features.push.ui.showPushDialog
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun Navigation(viewModel: NavigationViewModel = koinViewModel()) {
    val backStack = rememberNavBackStack(navSavedStateConfiguration, viewModel.startRoute)
    val action by viewModel.action.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onUiStarted(true)
        onStopOrDispose { viewModel.onUiStarted(false) }
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()
        onPauseOrDispose { }
    }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            NavigationViewModel.UiAction.SessionExpired -> backStack.replaceAll(listOf(Routes.Login))
            is NavigationViewModel.UiAction.OpenDeepLink -> backStack.replaceAll(handled.routes)
            is NavigationViewModel.UiAction.ShowPushDialog -> backStack.showPushDialog(handled.route)
            is NavigationViewModel.UiAction.OpenOnTop -> backStack.add(handled.route)
            NavigationViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        sceneStrategies = listOf(DialogSceneStrategy()),     // entries marked as dialogs draw over the one below
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),      // ViewModels are scoped to their entry
        ),
        entryProvider = entryProvider {
            onboardingEntries(backStack, onCompleted = viewModel::onIntroDone)
            nodesEntries(backStack, onNodeSelected = viewModel::onNodeSelected)
            homeEntries(backStack, onNodeSelected = viewModel::onNodeSelected, onLanguageSelected = viewModel::onLanguageSelected)
            newsEntries(backStack)
            entitiesEntries(backStack)
            offersEntries(backStack)
            authEntries(backStack)
            profileEntries(backStack)
            memberCheckEntries(backStack)
            pushEntries(backStack)
        },
    )
}
