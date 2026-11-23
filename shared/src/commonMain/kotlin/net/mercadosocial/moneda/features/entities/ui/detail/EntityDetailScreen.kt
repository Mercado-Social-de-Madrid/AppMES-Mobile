package net.mercadosocial.moneda.features.entities.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import org.jetbrains.compose.resources.StringResource
import mes_mobile_app.shared.generated.resources.benefit_request_email_subject
import mes_mobile_app.shared.generated.resources.balance_badge
import mes_mobile_app.shared.generated.resources.benefit_code_x
import mes_mobile_app.shared.generated.resources.benefit_in_person
import mes_mobile_app.shared.generated.resources.benefit_online
import mes_mobile_app.shared.generated.resources.benefit_request_email_subject_no_member
import mes_mobile_app.shared.generated.resources.benefits_not_for_intercoop
import mes_mobile_app.shared.generated.resources.contact
import mes_mobile_app.shared.generated.resources.dial_phone_entity
import mes_mobile_app.shared.generated.resources.distintivo_info
import mes_mobile_app.shared.generated.resources.entities_benefits
import mes_mobile_app.shared.generated.resources.entity_image
import mes_mobile_app.shared.generated.resources.entity_information
import mes_mobile_app.shared.generated.resources.entity_logo
import mes_mobile_app.shared.generated.resources.entity_map_location
import mes_mobile_app.shared.generated.resources.entity_not_available
import mes_mobile_app.shared.generated.resources.entity_offers
import mes_mobile_app.shared.generated.resources.img_default_balance_badge
import mes_mobile_app.shared.generated.resources.img_default_banner
import mes_mobile_app.shared.generated.resources.members_benefits
import mes_mobile_app.shared.generated.resources.no_benefit_currently
import mes_mobile_app.shared.generated.resources.no_offers_right_now
import mes_mobile_app.shared.generated.resources.products_and_services
import mes_mobile_app.shared.generated.resources.send_email_to_entity
import mes_mobile_app.shared.generated.resources.valid_until
import mes_mobile_app.shared.generated.resources.visit_website
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.entities.domain.ProviderOffer
import net.mercadosocial.moneda.util.formatDate
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.HtmlText
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.SocialProfilesRow
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.mailtoUri
import net.mercadosocial.moneda.util.preview_demo_data.previewProviderDetail
import net.mercadosocial.moneda.util.preview_demo_data.previewProviderDetailMinimal
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Test tag of the benefit section, which has no text of its own while the benefit is not loaded. */
const val BENEFIT_SECTION_TAG = "benefit_section"

/** What the user can do on the entity detail. */
data class EntityDetailActions(
    val onPhotoClick: (page: Int) -> Unit = {},
    val onMapClick: () -> Unit = {},
    val onBenefitLinkClick: (link: String) -> Unit = {},
    /** Opens the offer detail (spec `entity-detail`, "Entity offers"). */
    val onOfferClick: (offerId: String) -> Unit = {},
    /** Website, e-mail, phone, social profiles, the badge and links inside the texts. */
    val onOpenLink: (uri: String) -> Unit = {},
)

/** The entity detail (legacy `EntityInfoActivity`), read from the stored entity (spec `entity-detail`). */
@Composable
fun EntityDetailScreen(
    viewModel: EntityDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
    onOpenGallery: (photoUrls: List<String>, page: Int) -> Unit,
    onOpenOffer: (offerId: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val openLink: (String) -> Unit = { uri -> if (!uriHandler.tryOpenUri(uri)) viewModel.onLinkNotOpened() }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            is EntityDetailViewModel.UiAction.OpenLink -> openLink(handled.url)
            is EntityDetailViewModel.UiAction.OpenBenefitMail ->
                openLink(mailtoUri(handled.address, benefitMailSubject(handled.memberId)))
            EntityDetailViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.entity_information)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        val detail = state.detail
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            detail == null -> UnknownErrorView(message = stringResource(Res.string.entity_not_available), modifier = contentModifier)
            else -> EntityDetailContent(
                detail = detail,
                balanceBadgeUrl = state.balanceBadgeUrl,
                actions = EntityDetailActions(
                    onPhotoClick = { page -> onOpenGallery(detail.photoUrls, page) },
                    onMapClick = viewModel::onMapClick,
                    onBenefitLinkClick = viewModel::onBenefitLinkClick,
                    onOfferClick = onOpenOffer,
                    onOpenLink = openLink,
                ),
                modifier = contentModifier,
            )
        }
    }
}

/** Stateless; sections in the legacy order, each left out when it has no data. */
@Composable
fun EntityDetailContent(
    detail: ProviderDetail,
    balanceBadgeUrl: String?,
    actions: EntityDetailActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        EntityGalleryPager(photoUrls = detail.photoUrls, onPhotoClick = actions.onPhotoClick)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Header(detail)
            detail.shortDescription?.let { Text(it, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic) }
            detail.descriptionHtml?.let { HtmlText(it, actions.onOpenLink) }
            detail.servicesHtml?.let {
                SectionTitle(stringResource(Res.string.products_and_services))
                HtmlText(it, actions.onOpenLink)
            }
            ContactSection(detail, actions)
            detail.balanceUrl?.let { url -> BalanceBadge(badgeUrl = balanceBadgeUrl, onClick = { actions.onOpenLink(url) }) }
            // Unknown until the first sync after the update from version 2 (design D1): hidden, never "none".
            if (detail.detailsLoaded) {
                BenefitSection(detail.benefit, actions)
                OffersSection(detail.offers, actions.onOfferClick)
            }
        }
    }
}

@Composable
private fun Header(detail: ProviderDetail) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // A logo that fails to load is hidden, like a missing one.
        var logoFailed by remember(detail.logoUrl) { mutableStateOf(false) }
        if (detail.logoUrl != null && !logoFailed) {
            AsyncImage(
                model = detail.logoUrl,
                contentDescription = stringResource(Res.string.entity_logo),
                contentScale = ContentScale.Crop,
                onError = { logoFailed = true },
                modifier = Modifier.size(64.dp).clip(CircleShape),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(detail.name, style = MaterialTheme.typography.titleLarge)
            if (detail.categories.isNotEmpty()) {
                Text(detail.categoriesText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ContactSection(detail: ProviderDetail, actions: EntityDetailActions) {
    val hasActions = detail.website != null || detail.email != null || detail.phone != null || detail.location != null
    if (!hasActions && detail.socialProfiles.isEmpty()) return
    SectionTitle(stringResource(Res.string.contact))
    if (hasActions) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            detail.website?.let { url ->
                ContactButton(Icons.Filled.Home, stringResource(Res.string.visit_website)) { actions.onOpenLink(url) }
            }
            detail.email?.let { address ->
                ContactButton(Icons.Filled.Email, stringResource(Res.string.send_email_to_entity)) { actions.onOpenLink("mailto:$address") }
            }
            detail.phone?.let { number ->
                ContactButton(Icons.Filled.Phone, stringResource(Res.string.dial_phone_entity)) { actions.onOpenLink("tel:$number") }
            }
            if (detail.location != null) {
                ContactButton(Icons.Filled.Place, stringResource(Res.string.entity_map_location), actions.onMapClick)
            }
        }
    }
    if (detail.socialProfiles.isNotEmpty()) {
        SocialProfilesRow(detail.socialProfiles, onClick = { actions.onOpenLink(it.url) })
    }
}

@Composable
private fun ContactButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun BalanceBadge(badgeUrl: String?, onClick: () -> Unit) {
    val fallback = painterResource(Res.drawable.img_default_balance_badge)
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = badgeUrl,
            contentDescription = stringResource(Res.string.balance_badge),
            placeholder = fallback,
            error = fallback,
            fallback = fallback,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(72.dp),
        )
        Text(stringResource(Res.string.distintivo_info), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BenefitSection(benefit: BenefitInfo, actions: EntityDetailActions) {
    if (benefit == BenefitInfo.NotLoaded) return
    Column(modifier = Modifier.testTag(BENEFIT_SECTION_TAG), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.members_benefits))
        when (benefit) {
            BenefitInfo.NotLoaded -> Unit
            BenefitInfo.None -> Text(stringResource(Res.string.no_benefit_currently), style = MaterialTheme.typography.bodyLarge)
            is BenefitInfo.Active -> ActiveBenefit(benefit, actions)
        }
    }
}

@Composable
private fun ColumnScope.ActiveBenefit(benefit: BenefitInfo.Active, actions: EntityDetailActions) {
    // Each link button sits under the text it belongs to, so two links never look like the same button twice.
    benefit.texts.forMembersHtml?.let { HtmlText(it, actions.onOpenLink) }
    benefit.membersLink?.let { BenefitLinkButton(benefit.linkText, it, actions) }
    if (benefit.texts.forEntitiesHtml != null || benefit.entitiesLink != null) {
        Text(stringResource(Res.string.entities_benefits), style = MaterialTheme.typography.titleSmall)
        benefit.texts.forEntitiesHtml?.let { HtmlText(it, actions.onOpenLink) }
        benefit.entitiesLink?.let { BenefitLinkButton(benefit.linkText, it, actions) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        AvailabilityMark(stringResource(Res.string.benefit_in_person), benefit.inPerson)
        AvailabilityMark(stringResource(Res.string.benefit_online), benefit.online)
    }
    benefit.discountCode?.let { Text(stringResource(Res.string.benefit_code_x, it), style = MaterialTheme.typography.bodyLarge) }
    if (!benefit.includesIntercoopMembers) {
        Text(stringResource(Res.string.benefits_not_for_intercoop), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BenefitLinkButton(label: String?, link: String, actions: EntityDetailActions) {
    OutlinedButton(onClick = { actions.onBenefitLinkClick(link) }, modifier = Modifier.fillMaxWidth()) {
        Text(label ?: link)
    }
}

/** A check or a cross next to its label, so the meaning never depends on colour alone. */
@Composable
private fun AvailabilityMark(label: String, available: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            imageVector = if (available) Icons.Filled.Check else Icons.Filled.Close,
            contentDescription = null,
            tint = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun OffersSection(offers: List<ProviderOffer>, onOfferClick: (String) -> Unit) {
    HorizontalDivider()
    SectionTitle(stringResource(Res.string.entity_offers))
    if (offers.isEmpty()) {
        Text(stringResource(Res.string.no_offers_right_now), style = MaterialTheme.typography.bodyLarge)
        return
    }
    offers.forEach { offer -> OfferRow(offer, onClick = { onOfferClick(offer.id) }) }
}

/** Opens the offer detail; the offers table may not hold it yet, and the detail then says so (design D2). */
@Composable
private fun OfferRow(offer: ProviderOffer, onClick: () -> Unit) {
    val banner = painterResource(Res.drawable.img_default_banner)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = offer.imageUrl,
            contentDescription = stringResource(Res.string.entity_image),
            placeholder = banner,
            error = banner,
            fallback = banner,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
        )
        Column {
            Text(offer.title, style = MaterialTheme.typography.titleSmall)
            offer.endDate?.let {
                Text(
                    stringResource(Res.string.valid_until, formatDate(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Preview
@Composable
private fun EntityDetailPreview() {
    AppTheme { EntityDetailContent(detail = previewProviderDetail, balanceBadgeUrl = null, actions = EntityDetailActions()) }
}

@Preview
@Composable
private fun EntityDetailMinimalPreview() {
    AppTheme { EntityDetailContent(detail = previewProviderDetailMinimal, balanceBadgeUrl = null, actions = EntityDetailActions()) }
}

@Preview
@Composable
private fun EntityNotAvailablePreview() {
    AppTheme { UnknownErrorView(message = stringResource(Res.string.entity_not_available)) }
}

/** The benefit mail's subject resource: with the member number when the logged-in account has one (legacy text). */
fun benefitMailSubjectResource(memberId: String?): StringResource =
    if (memberId.isNullOrBlank()) Res.string.benefit_request_email_subject_no_member else Res.string.benefit_request_email_subject

private suspend fun benefitMailSubject(memberId: String?): String =
    if (memberId.isNullOrBlank()) getString(benefitMailSubjectResource(memberId))
    else getString(benefitMailSubjectResource(memberId), memberId)

