package net.mercadosocial.moneda.features.entities.domain

import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.util.toWebUrlOrNull
import net.mercadosocial.moneda.features.offers.domain.isCurrentOffer

private val DOUBLED_SCHEME = Regex("^https?://(?=https?://)", RegexOption.IGNORE_CASE)
private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
private const val MIN_PHONE_DIGITS = 6

/**
 * The address "Visit website" opens, or null to hide it: the legacy web-link rule ([toWebUrlOrNull]), after
 * collapsing a doubled scheme (`http://https://…`, in live data).
 */
fun websiteUrl(raw: String?): String? = toWebUrlOrNull(raw?.trim()?.replace(DOUBLED_SCHEME, ""))

/** A plain `local@domain.tld` check (legacy `isValidEmail`); a `mailto:` prefix is dropped. */
fun validEmail(raw: String?): String? =
    raw?.trim()?.removePrefix("mailto:")?.takeIf { EMAIL.matches(it) }

/**
 * The number "Dial" calls: the first of several (`999999999  /   9`, `910… , 610…`), as digits with a leading
 * `+` kept, or null when fewer than [MIN_PHONE_DIGITS] digits are left.
 */
fun dialNumber(raw: String?): String? {
    val first = raw?.split('/', ',', ';')?.firstOrNull()?.trim() ?: return null
    val digits = first.filter { it.isDigit() }
    if (digits.length < MIN_PHONE_DIGITS) return null
    return if (first.startsWith("+")) "+$digits" else digits
}

/** What tapping a benefit link does (legacy `onBenefitLinkClick`). */
sealed interface BenefitLink {
    data class Web(val url: String) : BenefitLink
    data class Email(val address: String) : BenefitLink
    data object Invalid : BenefitLink
}

fun classifyBenefitLink(raw: String): BenefitLink =
    validEmail(raw)?.let { BenefitLink.Email(it) }
        ?: websiteUrl(raw)?.let { BenefitLink.Web(it) }
        ?: BenefitLink.Invalid

/**
 * The offers the detail lists: active ones that end [today] or later, or have no end date, in API order. The
 * legacy app listed them all, expired and inactive included (a deliberate difference).
 */
fun currentOffers(offers: List<ProviderOffer>, today: LocalDate): List<ProviderOffer> =
    offers.filter { isCurrentOffer(it.active, it.endDate, today) }

/** Blank texts are dropped; the entities text only when it differs from the members one (ignoring spacing). */
fun benefitTexts(members: String?, entities: String?): BenefitTexts {
    val forMembers = members?.takeIf { it.isNotBlank() }
    val forEntities = entities?.takeIf { it.isNotBlank() && it.normalizedSpaces() != forMembers?.normalizedSpaces() }
    return BenefitTexts(forMembersHtml = forMembers, forEntitiesHtml = forEntities)
}

private fun String.normalizedSpaces(): String = trim().replace(Regex("\\s+"), " ")

/**
 * What a user without a session sees of a benefit (spec `entity-detail`, "Member-only benefit parts"): its texts,
 * marks and intercoop note, without the link buttons or the discount code, which only serve to claim it.
 */
fun BenefitInfo.forVisitor(): BenefitInfo =
    if (this is BenefitInfo.Active) copy(membersLink = null, entitiesLink = null, discountCode = null) else this

/** The location, when both coordinates are present and non-zero (legacy `latitude != 0 && longitude != 0`). */
fun geoPoint(latitude: Double?, longitude: Double?): GeoPoint? =
    if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) GeoPoint(latitude, longitude)
    else null
