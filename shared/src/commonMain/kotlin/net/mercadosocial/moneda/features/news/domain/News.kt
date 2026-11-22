package net.mercadosocial.moneda.features.news.domain

import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.util.formatDate
import net.mercadosocial.moneda.util.toWebUrlOrNull

/** A news item published by the selected node ("Noticia del MES"). */
data class News(
    val id: String,
    val title: String,
    val shortDescription: String,
    val descriptionHtml: String,
    val bannerUrl: String? = null,
    val publishedDate: LocalDateTime? = null,
    val moreInfoText: String? = null,
    val moreInfoUrl: String? = null,
) {
    companion object {
        fun emptyNews() = News(id = "", title = "", shortDescription = "", descriptionHtml = "")
    }

    /** `dd/MM/yyyy`, empty when the API date could not be read. */
    val publishedDateText: String
        get() = publishedDate?.let(::formatDate).orEmpty()

    /** The more-info link as an openable web URL, or null when it is not a web address. */
    val moreInfoWebUrl: String?
        get() = toWebUrlOrNull(moreInfoUrl)
}
