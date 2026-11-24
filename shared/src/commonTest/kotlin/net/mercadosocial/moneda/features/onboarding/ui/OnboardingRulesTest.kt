package net.mercadosocial.moneda.features.onboarding.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Spec `onboarding`, "Onboarding navigation" (back) and "Onboarding pages" (the logo). */
class OnboardingRulesTest {

    @Test
    fun backGoesToThePreviousPage() {
        assertEquals(2, onboardingBackTarget(3))                  // back on the fourth slide shows the third
        assertEquals(5, onboardingBackTarget(6))                  // from the node page to the last slide
    }

    @Test
    fun backOnTheFirstSlideLeavesTheApp() {
        assertNull(onboardingBackTarget(0))
    }

    @Test
    fun theLogoShowsOnEverySlideButTheFirst() {
        assertEquals(listOf(false, true, true, true, true, true, false), (0 until ONBOARDING_PAGE_COUNT).map(::onboardingShowsLogo))
    }
}
