package net.mercadosocial.moneda

import net.mercadosocial.moneda.features.push.ui.NotificationPermissionViewModel
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.appupdate.data.AppUpdateLocalDS
import net.mercadosocial.moneda.features.appupdate.data.AppUpdateRepository
import net.mercadosocial.moneda.features.appupdate.ui.AppUpdateViewModel
import net.mercadosocial.moneda.features.auth.data.AuthRemoteDS
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.SessionCacheDS
import net.mercadosocial.moneda.features.auth.ui.login.LoginViewModel
import net.mercadosocial.moneda.features.auth.ui.register.RegisterViewModel
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.SessionHolder
import net.mercadosocial.moneda.api.createHttpClient
import net.mercadosocial.moneda.database.AppDatabase
import net.mercadosocial.moneda.features.categories.data.CategoriesDao
import net.mercadosocial.moneda.features.categories.data.CategoriesRemoteDS
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.entities.data.ProvidersDao
import net.mercadosocial.moneda.features.entities.data.ProvidersRemoteDS
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.entities.domain.MapStyle
import net.mercadosocial.moneda.features.entities.ui.EntitiesViewModel
import net.mercadosocial.moneda.features.entities.ui.detail.EntityDetailViewModel
import net.mercadosocial.moneda.features.home.data.WhatsNewCacheDS
import net.mercadosocial.moneda.features.membercard.data.MemberCardLocalDS
import net.mercadosocial.moneda.features.onboarding.data.OnboardingLocalDS
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRemoteDS
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRepository
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckViewModel
import net.mercadosocial.moneda.features.membercheck.ui.MemberScannerViewModel
import net.mercadosocial.moneda.features.membercard.ui.MemberCardViewModel
import net.mercadosocial.moneda.features.home.domain.WhatsNewUseCase
import net.mercadosocial.moneda.features.highlighted.ui.HighlightedViewModel
import net.mercadosocial.moneda.features.home.ui.HomeViewModel
import net.mercadosocial.moneda.features.news.data.NewsDao
import net.mercadosocial.moneda.features.news.data.NewsRemoteDS
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.news.ui.detail.NewsDetailViewModel
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.offers.data.OffersDao
import net.mercadosocial.moneda.features.offers.data.OffersRemoteDS
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.offers.ui.detail.OfferDetailViewModel
import net.mercadosocial.moneda.features.nodes.domain.ChangeNodeUseCase
import net.mercadosocial.moneda.features.nodes.ui.NodeSelectionViewModel
import net.mercadosocial.moneda.features.sync.data.SyncCacheDS
import net.mercadosocial.moneda.features.profile.data.ProfileRemoteDS
import net.mercadosocial.moneda.features.profile.data.ProfileRepository
import net.mercadosocial.moneda.features.profile.domain.ChangeProfileImageUseCase
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel
import net.mercadosocial.moneda.features.push.data.KmpNotifierPushService
import net.mercadosocial.moneda.features.push.data.PushTopicsLocalDS
import net.mercadosocial.moneda.features.push.domain.PushService
import net.mercadosocial.moneda.features.push.domain.PushTopicsSync
import net.mercadosocial.moneda.shared.push.PushEventsHolder
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.shared.navigation.DeepLinkHolder
import net.mercadosocial.moneda.shared.navigation.NavigationViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

fun appModule(appConfig: AppConfig) = module {
    single { appConfig }
    single { ApiEndpoint(baseUrl = InstanceConfig.BASE_URL, publicUrl = InstanceConfig.PUBLIC_URL) }
    single { MapStyle(InstanceConfig.MAP_STYLE_URL) }                    // the entities map (U5)
    /** "Today" for date rules (current offers); tests pass a fixed clock. */
    single<Clock> { Clock.System }
}

val dataModule = module {
    single<Json> {
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }
    }
    singleOf(::SessionHolder)
    singleOf(::DeepLinkHolder)
    single<HttpClient> {
        createHttpClient(
            engine = get(),
            json = get(),
            apiEndpoint = get(),
            sessionHolder = get(),
            contentLanguage = get(),
            appConfig = get(),
        )
    }

    // --- appupdate ---
    singleOf(::AppUpdateLocalDS)
    singleOf(::AppUpdateRepository)

    // --- auth ---
    singleOf(::AuthRemoteDS)
    singleOf(::SessionCacheDS)
    singleOf(::AuthRepository)

    // --- categories ---
    single<CategoriesDao> { get<AppDatabase>().categoriesDao() }
    singleOf(::CategoriesRemoteDS)
    singleOf(::CategoriesRepository)

    // --- entities ---
    single<ProvidersDao> { get<AppDatabase>().providersDao() }
    singleOf(::ProvidersRemoteDS)
    singleOf(::ProvidersRepository)

    // --- home ---
    singleOf(::WhatsNewCacheDS)
    factoryOf(::WhatsNewUseCase)

    // --- membercard ---
    singleOf(::MemberCardLocalDS)

    // --- onboarding ---
    singleOf(::OnboardingLocalDS)

    // --- membercheck ---
    singleOf(::MemberCheckRemoteDS)
    singleOf(::MemberCheckRepository)

    // --- news ---
    single<NewsDao> { get<AppDatabase>().newsDao() }
    singleOf(::NewsRemoteDS)
    singleOf(::NewsRepository)

    // --- offers ---
    single<OffersDao> { get<AppDatabase>().offersDao() }
    singleOf(::OffersRemoteDS)
    singleOf(::OffersRepository)

    // --- nodes ---
    singleOf(::NodeCacheDS)
    singleOf(::ContentLanguageProvider)
    singleOf(::NodesRemoteDS)
    singleOf(::NodesRepository)

    // --- profile ---
    singleOf(::ProfileRemoteDS)
    singleOf(::ProfileRepository)
    factoryOf(::ChangeProfileImageUseCase)

    // --- push ---
    singleOf(::PushEventsHolder)
    single { KmpNotifierPushService(holder = get()) } bind PushService::class   // started by the platforms (U17)
    singleOf(::PushTopicsLocalDS)
    // Its own app-wide scope: a reconcile outlives the sync that requested it (design D2).
    single { PushTopicsSync(get(), get(), get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default)) }

    // --- sync ---
    singleOf(::SyncCacheDS)
    singleOf(::RefreshAllDataUseCase)
    factoryOf(::ChangeNodeUseCase)
}

val viewModelsModule = module {
    viewModelOf(::NavigationViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::AppUpdateViewModel)
    viewModelOf(::MemberCardViewModel)
    // Two String parameters: taken by position, not by type.
    viewModel { (city: String, memberId: String) -> MemberCheckViewModel(city, memberId, get(), get()) }
    viewModelOf(::MemberScannerViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::EntitiesViewModel)
    viewModelOf(::EntityDetailViewModel)
    viewModelOf(::NodeSelectionViewModel)
    viewModelOf(::NewsDetailViewModel)
    viewModelOf(::HighlightedViewModel)
    viewModelOf(::NotificationPermissionViewModel)
    viewModelOf(::OfferDetailViewModel)
    viewModelOf(::ProfileViewModel)
}

expect val platformModule: Module

fun initKoin(appConfig: AppConfig, config: KoinAppDeclaration? = null): KoinApplication =
    startKoin {
        config?.invoke(this)
        modules(appModule(appConfig), dataModule, viewModelsModule, platformModule)
    }
