package net.mercadosocial.moneda.testutil

import net.mercadosocial.moneda.features.news.data.FakeNewsDao
import net.mercadosocial.moneda.features.news.data.NewsRemoteDS
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.ChangeNodeUseCase
import net.mercadosocial.moneda.features.sync.data.SyncCacheDS
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.fixtures.NODES_JSON

/** The real data layer over fake infrastructure (MockEngine, MapSettings, FakeNewsDao), for ViewModel tests. */
class AppGraph {
    val env = TestEnvironment { request ->
        if (request.url.encodedPath.endsWith("/nodes/")) respondJson(NODES_JSON) else respondJson(NEWS_JSON)
    }
    val newsDao = FakeNewsDao()
    val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    val newsRepository = NewsRepository(newsDao, NewsRemoteDS(env.client), nodesRepository, testApiEndpoint)
    val refreshAllData = RefreshAllDataUseCase(nodesRepository, newsRepository, SyncCacheDS(env.settings, testJson), env.contentLanguage)
    val changeNode = ChangeNodeUseCase(nodesRepository, refreshAllData)
}
