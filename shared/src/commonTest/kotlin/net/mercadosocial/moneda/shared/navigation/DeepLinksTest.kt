package net.mercadosocial.moneda.shared.navigation

import net.mercadosocial.moneda.testutil.TEST_HOST
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** `parseDeepLink` (doc 04); spec `member-check`, "Member card links open the app" (design D3). */
class DeepLinksTest {

    private val card = "https://$TEST_HOST/socia/?city=mad&member_id=1234"

    @Test
    fun memberLinkWithANodeOpensTheCheckOverTheHome() {
        assertEquals(
            listOf(Routes.Home, Routes.MemberCheck(city = "mad", memberId = "1234")),
            parseDeepLink(card, TEST_PUBLIC_URL, base = Routes.Home),
        )
    }

    @Test
    fun memberLinkWithoutANodeOpensTheCheckOverNodeSelection() {
        assertEquals(
            listOf(Routes.NodeSelection, Routes.MemberCheck(city = "mad", memberId = "1234")),
            parseDeepLink(card, TEST_PUBLIC_URL, base = Routes.NodeSelection),
        )
    }

    /** U15: a link on a fresh install opens the check over the onboarding. */
    @Test
    fun memberLinkOnAFreshInstallOpensTheCheckOverTheOnboarding() {
        assertEquals(
            listOf(Routes.Onboarding, Routes.MemberCheck(city = "mad", memberId = "1234")),
            parseDeepLink(card, TEST_PUBLIC_URL, base = Routes.Onboarding),
        )
    }

    @Test
    fun invalidMemberLinkStillOpensTheDialog() {
        assertEquals(
            listOf(Routes.Home, Routes.MemberCheck(city = null, memberId = null)),
            parseDeepLink("https://$TEST_HOST/socia/?city=mad", TEST_PUBLIC_URL, base = Routes.Home),
        )
    }

    @Test
    fun otherUrlsAreNotMapped() {
        assertNull(parseDeepLink("https://$TEST_HOST/qr/abc", TEST_PUBLIC_URL, base = Routes.Home))
        assertNull(parseDeepLink("https://other.example.org/socia/?city=mad&member_id=1", TEST_PUBLIC_URL, base = Routes.Home))
    }
}
