package net.mercadosocial.moneda.features.sync.domain

/** Each kind of content `RefreshAllDataUseCase` syncs; keys its per-content failures. */
enum class SyncedContent { Nodes, News, Categories, Providers, Offers }
