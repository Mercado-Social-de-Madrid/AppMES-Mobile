package net.mercadosocial.moneda.features.push.ui

import net.mercadosocial.moneda.testutil.ViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec `push-notifications`, "Notification permission" (legacy `NoveltiesFragment` with Dexter). */
class NotificationPermissionViewModelTest : ViewModelTest() {

    private val viewModel = NotificationPermissionViewModel()

    @Test
    fun neverAskedAsksTheSystem() {
        viewModel.onPermissionState(NotificationPermission.NotDetermined)

        assertEquals(NotificationPermissionViewModel.UiAction.RequestNotificationPermission, viewModel.action.value)
        viewModel.onActionDone(NotificationPermissionViewModel.UiAction.RequestNotificationPermission)
        assertEquals(NotificationPermissionViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun refusedOnceShowsTheExplanationAndAcceptAsksAgain() {
        viewModel.onPermissionState(NotificationPermission.Denied)
        assertTrue(viewModel.state.value.rationale)
        assertEquals(NotificationPermissionViewModel.UiAction.None, viewModel.action.value, "not asked before the explanation")

        viewModel.onRationaleAccepted()
        assertFalse(viewModel.state.value.rationale)
        assertEquals(NotificationPermissionViewModel.UiAction.RequestNotificationPermission, viewModel.action.value)
    }

    @Test
    fun cancelClosesTheExplanationWithoutAsking() {
        viewModel.onPermissionState(NotificationPermission.Denied)

        viewModel.onRationaleCancelled()
        assertFalse(viewModel.state.value.rationale)
        assertEquals(NotificationPermissionViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun grantedOrRefusedForGoodAsksNothing() {
        viewModel.onPermissionState(NotificationPermission.Granted)
        viewModel.onPermissionState(NotificationPermission.DeniedAlways)

        assertFalse(viewModel.state.value.rationale)
        assertEquals(NotificationPermissionViewModel.UiAction.None, viewModel.action.value)
    }
}
