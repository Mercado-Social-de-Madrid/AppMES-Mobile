package net.mercadosocial.moneda.features.news.data

import be.digitalia.compose.htmlconverter.htmlToString
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.news.domain.parseApiDate

fun NewsResponse.toDbNews(): NewsEntity = NewsEntity(
    id = id,
    title = title,
    shortDescription = shortDescription.orEmpty(),
    description = description.orEmpty(),
    bannerImage = bannerImage?.takeIf { it.isNotBlank() },
    publishedDate = publishedDate,
    moreInfoText = moreInfoText,
    moreInfoUrl = moreInfoUrl,
)

fun NewsEntity.toDomainNews(mediaUrl: String): News = News(
    id = id,
    title = title,
    shortDescription = htmlToString(shortDescription).trim(),
    descriptionHtml = description,
    bannerUrl = bannerImage?.let { if (it.startsWith("http")) it else mediaUrl + it },
    publishedDate = parseApiDate(publishedDate),
    moreInfoText = moreInfoText,
    moreInfoUrl = moreInfoUrl,
)
