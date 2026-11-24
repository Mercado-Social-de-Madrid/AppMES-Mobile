package net.mercadosocial.moneda.features.membercheck.domain

import net.mercadosocial.moneda.features.membercheck.domain.MemberLinkResult.Invalid
import net.mercadosocial.moneda.features.membercheck.domain.MemberLinkResult.NotAMemberLink
import net.mercadosocial.moneda.features.membercheck.domain.MemberLinkResult.Valid
import net.mercadosocial.moneda.testutil.TEST_HOST
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals

/** Characterization of the legacy `MemberCheckHelper.parseUrlAndCheck` (design D3). */
class MemberLinkTest {

    private fun parse(text: String) = parseMemberLink(text, TEST_PUBLIC_URL)

    @Test
    fun theCardsOwnCodeIsValid() {
        val code = testApiEndpoint.memberCardUrl(city = "ara", memberId = "1234")      // what U11's card encodes
        assertEquals(Valid(MemberLink(city = "ara", memberId = "1234")), parse(code))
    }

    @Test
    fun bothPathFormsAndTrimmedValues() {
        assertEquals(Valid(MemberLink("mad", "1")), parse("https://$TEST_HOST/socia?city=mad&member_id=1"))
        assertEquals(Valid(MemberLink("mad", "1")), parse("https://$TEST_HOST/socia/?city=mad&member_id=1"))
        assertEquals(Valid(MemberLink("mad", "1")), parse("  https://$TEST_HOST/socia/?city=%20mad%20&member_id=1 \n"))
        assertEquals(Valid(MemberLink("mad", "1")), parse("https://${TEST_HOST.uppercase()}/socia/?city=mad&member_id=1"))
    }

    @Test
    fun missingOrBlankValuesAreInvalid() {
        assertEquals(Invalid, parse("https://$TEST_HOST/socia/?city=mad"))
        assertEquals(Invalid, parse("https://$TEST_HOST/socia/?member_id=1234"))
        assertEquals(Invalid, parse("https://$TEST_HOST/socia/?city=&member_id=1234"))
        assertEquals(Invalid, parse("https://$TEST_HOST/socia/?city=mad&member_id=%20"))
        assertEquals(Invalid, parse("https://$TEST_HOST/socia/"))
    }

    @Test
    fun otherCodesAreNotMemberLinks() {
        listOf(
            "https://other.example.org/socia/?city=mad&member_id=1",                    // another site (a fork's)
            "http://$TEST_HOST/socia/?city=mad&member_id=1",                            // not https
            "https://$TEST_HOST/qr/abc",                                                // the dropped payment codes
            "https://$TEST_HOST/sociax/?city=mad&member_id=1",
            "https://$TEST_HOST/?city=mad&member_id=1",
            "hola, esto no es un carnet",
            "",
        ).forEach { assertEquals(NotAMemberLink, parse(it), it) }
    }
}
