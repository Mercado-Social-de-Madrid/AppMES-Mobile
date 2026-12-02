package net.mercadosocial.moneda.features.appupdate.data

import net.mercadosocial.moneda.features.appupdate.domain.AppStoreRelease

/** The first result with a version and a store page; null when the app is not in that store. */
fun AppStoreLookupResponse.toDomainRelease(): AppStoreRelease? = results.firstNotNullOfOrNull { app ->
    val version = app.version?.takeIf { it.isNotBlank() } ?: return@firstNotNullOfOrNull null
    val url = app.trackViewUrl?.takeIf { it.isNotBlank() } ?: return@firstNotNullOfOrNull null
    AppStoreRelease(version = version, storeUrl = url, minimumOsVersion = app.minimumOsVersion?.takeIf { it.isNotBlank() })
}
