package net.mercadosocial.moneda.testutil

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import net.mercadosocial.moneda.features.push.data.FakePushService
import net.mercadosocial.moneda.features.push.data.PushTopicsLocalDS
import net.mercadosocial.moneda.features.push.domain.PushTopicsSync
import net.mercadosocial.moneda.features.categories.data.CategoriesRemoteDS
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.categories.data.FakeCategoriesDao
import net.mercadosocial.moneda.features.entities.data.FakeProvidersDao
import net.mercadosocial.moneda.features.entities.data.ProvidersRemoteDS
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.news.data.FakeNewsDao
import net.mercadosocial.moneda.features.news.data.NewsRemoteDS
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.ChangeNodeUseCase
import net.mercadosocial.moneda.features.sync.data.SyncCacheDS
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.features.offers.data.FakeOffersDao
import net.mercadosocial.moneda.features.offers.data.OffersRemoteDS
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.auth.data.AuthRemoteDS
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.SessionCacheDS

/** The real data layer over fake infrastructure (MockEngine, MapSettings, fake DAOs), for ViewModel tests. */
class AppGraph {
    val env = TestEnvironment { request -> respondFixture(request) }
    val newsDao = FakeNewsDao()
    val categoriesDao = FakeCategoriesDao()
    val providersDao = FakeProvidersDao()
    val offersDao = FakeOffersDao()
    val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    val newsRepository = NewsRepository(newsDao, NewsRemoteDS(env.client), nodesRepository, testApiEndpoint)
    val categoriesRepository = CategoriesRepository(categoriesDao, CategoriesRemoteDS(env.client), nodesRepository)
    val providersRepository =
        ProvidersRepository(providersDao, ProvidersRemoteDS(env.client), categoriesRepository, nodesRepository, testApiEndpoint)
    val offersRepository = OffersRepository(offersDao, OffersRemoteDS(env.client), nodesRepository, testApiEndpoint)
    val sessionCacheDS = SessionCacheDS(env.settings, testJson)
    val authRepository = AuthRepository(AuthRemoteDS(env.client), sessionCacheDS, env.sessionHolder, testApiEndpoint)
    val pushService = FakePushService()
    /** Unconfined: a reconcile runs inline, so a test sees its topic calls as soon as the sync's nodes step ends. */
    val pushTopicsSync = PushTopicsSync(
        env.nodeCacheDS, env.contentLanguage, PushTopicsLocalDS(env.settings, testJson), pushService,
        CoroutineScope(Dispatchers.Unconfined),
    )
    val refreshAllData = RefreshAllDataUseCase(
        nodesRepository = nodesRepository,
        newsRepository = newsRepository,
        categoriesRepository = categoriesRepository,
        providersRepository = providersRepository,
        offersRepository = offersRepository,
        syncCacheDS = SyncCacheDS(env.settings, testJson),
        contentLanguage = env.contentLanguage,
        pushTopicsSync = pushTopicsSync,
    )
    val changeNode = ChangeNodeUseCase(nodesRepository, refreshAllData, authRepository)
}
