package net.mercadosocial.moneda.util.preview_demo_data

import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.features.news.domain.News

val news1 = News.emptyNews().copy(
    id = "96",
    title = "MESticio de invierno: reserva el 10 de diciembre",
    shortDescription = "La fiesta con la que la red cierra el año. Jueves 10 de diciembre.",
    descriptionHtml = "<p>Hay una noche al a&ntilde;o en que la red deja las reuniones y se junta a <strong>brindar</strong>.</p>",
    publishedDate = LocalDateTime(2026, 11, 19, 11, 55),
    moreInfoText = "Reserva la fecha",
    moreInfoUrl = "https://www.mercadosocial.madrid/",
)

val news2 = News.emptyNews().copy(
    id = "95",
    title = "Presentación del video Autoconsumo en bloques de pisos",
    shortDescription = "Desde el Grupo Local de Madrid y el MES te invitamos a la presentación.",
    publishedDate = LocalDateTime(2026, 11, 12, 9, 1),
)
