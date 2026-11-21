package net.mercadosocial.moneda.testutil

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

/** The real data layer over fake infrastructure (MockEngine, MapSettings, fake DAOs), for ViewModel tests. */
class AppGraph {
    val env = TestEnvironment { request -> respondFixture(request) }
    val newsDao = FakeNewsDao()
    val categoriesDao = FakeCategoriesDao()
    val providersDao = FakeProvidersDao()
    val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    val newsRepository = NewsRepository(newsDao, NewsRemoteDS(env.client), nodesRepository, testApiEndpoint)
    val categoriesRepository = CategoriesRepository(categoriesDao, CategoriesRemoteDS(env.client), nodesRepository)
    val providersRepository =
        ProvidersRepository(providersDao, ProvidersRemoteDS(env.client), categoriesRepository, nodesRepository, testApiEndpoint)
    val refreshAllData = RefreshAllDataUseCase(
        nodesRepository = nodesRepository,
        newsRepository = newsRepository,
        categoriesRepository = categoriesRepository,
        providersRepository = providersRepository,
        syncCacheDS = SyncCacheDS(env.settings, testJson),
        contentLanguage = env.contentLanguage,
    )
    val changeNode = ChangeNodeUseCase(nodesRepository, refreshAllData)
}
