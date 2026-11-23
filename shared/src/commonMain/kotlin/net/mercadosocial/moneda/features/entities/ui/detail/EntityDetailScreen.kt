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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import mes_mobile_app.shared.generated.resources.ic_benefit_no
import mes_mobile_app.shared.generated.resources.ic_benefit_yes
import mes_mobile_app.shared.generated.resources.ic_contact_map
import mes_mobile_app.shared.generated.resources.ic_contact_web
import mes_mobile_app.shared.generated.resources.ic_drawer_email
import mes_mobile_app.shared.generated.resources.ic_legacy_phone
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.shared.ui.legacy.CircleIconButton
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.MesTitleBand
import net.mercadosocial.moneda.shared.ui.legacy.SectionBanner
import net.mercadosocial.moneda.theme.MesColors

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
            snackbarHostState.showMesSnackbar(text, message.kind)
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

/**
 * Stateless; the legacy `activity_entity_info` as one column on `grey_info` (design D5 of `ui-legacy-parity`): the
 * opaque title band first (no overlap), the gallery, the logo and categories, the texts, the contact circles, the
 * badge, then the purple section banners. Each section is left out when it has no data.
 */
@Composable
fun EntityDetailContent(
    detail: ProviderDetail,
    balanceBadgeUrl: String?,
    actions: EntityDetailActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        MesTitleBand(detail.name)
        EntityGalleryPager(photoUrls = detail.photoUrls, onPhotoClick = actions.onPhotoClick)
        LogoAndCategories(detail)
        HorizontalDivider(color = MesColors.Separator)
        detail.shortDescription?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).padding(12.dp),
            )
        }
        detail.descriptionHtml?.let { HtmlText(it, actions.onOpenLink, Modifier.padding(horizontal = 12.dp).padding(top = 12.dp)) }
        detail.servicesHtml?.let {
            SubTitle(stringResource(Res.string.products_and_services), Modifier.padding(start = 12.dp, top = 12.dp, bottom = 7.dp))
            HtmlText(it, actions.onOpenLink, Modifier.padding(horizontal = 12.dp))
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

/**
 * The logo in a 3 dp orange ring (100 dp) and the categories beside it. The legacy logo overlapped the gallery by
 * 50 dp; by the "no overlap" decision it sits below it.
 */
@Composable
private fun LogoAndCategories(detail: ProviderDetail) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp, bottom = 10.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A logo that fails to load is hidden, like a missing one.
        var logoFailed by remember(detail.logoUrl) { mutableStateOf(false) }
        if (detail.logoUrl != null && !logoFailed) {
            AsyncImage(
                model = detail.logoUrl,
                contentDescription = stringResource(Res.string.entity_logo),
                contentScale = ContentScale.Crop,
                onError = { logoFailed = true },
                modifier = Modifier
                    .size(100.dp)
                    .background(MesColors.OrangeMes, CircleShape)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
        if (detail.categories.isNotEmpty()) {
            Text(detail.categoriesText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
        }
    }
}

/** Legacy "Contacto": orange circles with black icons, then the social profiles in purple circles. */
@Composable
private fun ContactSection(detail: ProviderDetail, actions: EntityDetailActions) {
    val hasActions = detail.website != null || detail.email != null || detail.phone != null || detail.location != null
    if (!hasActions && detail.socialProfiles.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(Res.string.contact),
            style = MaterialTheme.typography.bodyLarge,
            color = MesColors.Purple,
            modifier = Modifier.padding(bottom = 7.dp),
        )
        if (hasActions) {
            Row(modifier = Modifier.padding(bottom = 12.dp)) {
                detail.website?.let { url ->
                    CircleIconButton(painterResource(Res.drawable.ic_contact_web), stringResource(Res.string.visit_website), { actions.onOpenLink(url) })
                }
                detail.email?.let { address ->
                    CircleIconButton(painterResource(Res.drawable.ic_drawer_email), stringResource(Res.string.send_email_to_entity), { actions.onOpenLink("mailto:$address") })
                }
                detail.phone?.let { number ->
                    CircleIconButton(painterResource(Res.drawable.ic_legacy_phone), stringResource(Res.string.dial_phone_entity), { actions.onOpenLink("tel:$number") })
                }
                if (detail.location != null) {
                    CircleIconButton(painterResource(Res.drawable.ic_contact_map), stringResource(Res.string.entity_map_location), actions.onMapClick)
                }
            }
        }
        if (detail.socialProfiles.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.Center) {
                detail.socialProfiles.forEach { profile -> SocialCircle(profile) { actions.onOpenLink(profile.url) } }
            }
        }
    }
}

/** Legacy `BtnRRSS`: a 50 dp purple circle with the profile's logo in white. */
@Composable
private fun SocialCircle(profile: SocialProfile, onClick: () -> Unit) {
    val placeholder = rememberVectorPainter(Icons.Filled.Share)
    Box(
        modifier = Modifier
            .padding(5.dp)
            .size(50.dp)
            .clip(CircleShape)
            .background(MesColors.Purple)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = profile.logoUrl,
            contentDescription = profile.name,
            fallback = placeholder,
            error = placeholder,
            colorFilter = ColorFilter.tint(Color.White),
            modifier = Modifier.size(26.dp),
        )
    }
}

/** Legacy `view_distintivo`: the purple text, then the badge 150 dp high; the whole row opens the balance. */
@Composable
private fun BalanceBadge(badgeUrl: String?, onClick: () -> Unit) {
    val fallback = painterResource(Res.drawable.img_default_balance_badge)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.distintivo_info),
            style = MaterialTheme.typography.bodyMedium,
            color = MesColors.Purple,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
        )
        AsyncImage(
            model = badgeUrl,
            contentDescription = stringResource(Res.string.balance_badge),
            placeholder = fallback,
            error = fallback,
            fallback = fallback,
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(150.dp).padding(bottom = 30.dp),
        )
    }
}

@Composable
private fun BenefitSection(benefit: BenefitInfo, actions: EntityDetailActions) {
    if (benefit == BenefitInfo.NotLoaded) return
    Column(modifier = Modifier.testTag(BENEFIT_SECTION_TAG)) {
        SectionBanner(stringResource(Res.string.members_benefits))
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            when (benefit) {
                BenefitInfo.NotLoaded -> Unit
                BenefitInfo.None -> Text(stringResource(Res.string.no_benefit_currently), style = MaterialTheme.typography.bodyMedium)
                is BenefitInfo.Active -> ActiveBenefit(benefit, actions)
            }
        }
    }
}

@Composable
private fun ColumnScope.ActiveBenefit(benefit: BenefitInfo.Active, actions: EntityDetailActions) {
    // Each link button sits under the text it belongs to, so two links never look like the same button twice.
    benefit.texts.forMembersHtml?.let { HtmlText(it, actions.onOpenLink, Modifier.padding(bottom = 16.dp)) }
    benefit.membersLink?.let { BenefitLinkButton(benefit.linkText, it, actions) }
    if (benefit.texts.forEntitiesHtml != null || benefit.entitiesLink != null) {
        SubTitle(stringResource(Res.string.entities_benefits), Modifier.padding(bottom = 7.dp))
        benefit.texts.forEntitiesHtml?.let { HtmlText(it, actions.onOpenLink, Modifier.padding(bottom = 16.dp)) }
        benefit.entitiesLink?.let { BenefitLinkButton(benefit.linkText, it, actions) }
    }
    AvailabilityMark(stringResource(Res.string.benefit_in_person), benefit.inPerson)
    AvailabilityMark(stringResource(Res.string.benefit_online), benefit.online, Modifier.padding(bottom = 16.dp))
    benefit.discountCode?.let {
        Text(stringResource(Res.string.benefit_code_x, it), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 16.dp))
    }
    if (!benefit.includesIntercoopMembers) {
        Text(stringResource(Res.string.benefits_not_for_intercoop), style = MaterialTheme.typography.bodyMedium, color = MesColors.GreyReadable)
    }
}

@Composable
private fun ColumnScope.BenefitLinkButton(label: String?, link: String, actions: EntityDetailActions) {
    MesButton(
        text = label ?: link,
        onClick = { actions.onBenefitLinkClick(link) },
        modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp),
    )
}

/** Legacy `drawableStart` check or cross next to its label, so the meaning never depends on colour alone. */
@Composable
private fun AvailabilityMark(label: String, available: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(if (available) Res.drawable.ic_benefit_yes else Res.drawable.ic_benefit_no),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun OffersSection(offers: List<ProviderOffer>, onOfferClick: (String) -> Unit) {
    SectionBanner(stringResource(Res.string.entity_offers))
    if (offers.isEmpty()) {
        Text(
            stringResource(Res.string.no_offers_right_now),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 10.dp).padding(12.dp),
        )
        return
    }
    offers.forEach { offer -> OfferRow(offer, onClick = { onOfferClick(offer.id) }) }
}

/**
 * Legacy `row_entity_offer`: the image 120 dp high across the row, then the title (bold, grey) and the date (grey).
 * Opens the offer detail; the offers table may not hold it yet, and the detail then says so.
 */
@Composable
private fun OfferRow(offer: ProviderOffer, onClick: () -> Unit) {
    val banner = painterResource(Res.drawable.img_default_banner)
    Column(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        AsyncImage(
            model = offer.imageUrl,
            contentDescription = stringResource(Res.string.entity_image),
            placeholder = banner,
            error = banner,
            fallback = banner,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(120.dp).background(Color.White),
        )
        Column(modifier = Modifier.padding(15.dp)) {
            Text(
                offer.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MesColors.GreyReadable,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            offer.endDate?.let {
                Text(
                    stringResource(Res.string.valid_until, formatDate(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MesColors.GreyReadable,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

/** Legacy bold 15 sp sub-heading ("Productos y servicios", "Ventajas para entidades"). */
@Composable
private fun SubTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = modifier)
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

