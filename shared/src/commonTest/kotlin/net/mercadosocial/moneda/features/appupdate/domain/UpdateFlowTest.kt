package net.mercadosocial.moneda.features.appupdate.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `app-update`, "Android update flow". */
class UpdateFlowTest {

    @Test
    fun aNormalReleaseUsesTheFlexibleFlow() {
        assertEquals(UpdateFlow.Flexible, chooseUpdateFlow(priority = 0, flexibleAllowed = true, immediateAllowed = true))
        assertEquals(UpdateFlow.Flexible, chooseUpdateFlow(priority = 3, flexibleAllowed = true, immediateAllowed = true))
    }

    @Test
    fun aHighPriorityReleaseUsesTheImmediateFlowWhenAllowed() {
        assertEquals(UpdateFlow.Immediate, chooseUpdateFlow(priority = 4, flexibleAllowed = true, immediateAllowed = true))
        assertEquals(UpdateFlow.Immediate, chooseUpdateFlow(priority = 5, flexibleAllowed = true, immediateAllowed = true))
        assertEquals(UpdateFlow.Flexible, chooseUpdateFlow(priority = 5, flexibleAllowed = true, immediateAllowed = false))
    }

    @Test
    fun immediateWhenFlexibleIsNotAllowed() {
        assertEquals(UpdateFlow.Immediate, chooseUpdateFlow(priority = 0, flexibleAllowed = false, immediateAllowed = true))
    }

    @Test
    fun theStorePageWhenNeitherIsAllowed() {
        assertEquals(UpdateFlow.StorePage, chooseUpdateFlow(priority = 0, flexibleAllowed = false, immediateAllowed = false))
        assertEquals(UpdateFlow.StorePage, chooseUpdateFlow(priority = 5, flexibleAllowed = false, immediateAllowed = false))
    }
}
