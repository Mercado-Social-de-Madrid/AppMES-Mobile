package net.mercadosocial.moneda.fixtures

/**
 * GET api/v2/nodes/2/news/?limit=100 captured from the live API on 2026-11-20 (Madrid, es): seven real items
 * chosen for their edge cases (HTML short description, empty banner, scheme-less / email / free-text
 * more-info URLs, null more-info text). Descriptions are shortened and the items are deliberately not in
 * date order.
 */
val NEWS_JSON = """
[
  {
    "id": "95",
    "banner_image": "news/7295c163-aa1b-42db-be37-b0f0d6cc443c.jpg",
    "title": "¡HOY! Desde el Grupo Local de Madrid y el Grupo de Jóvenes de Som Energia os invitamos a asistir a la presentación del video Autoconsumo en bloques de pisos.",
    "short_description": "Presentación del video Autoconsumo en bloques de pisos.",
    "description": "<p>Hola!<br />\r\n<br />\r\n🎥 Desde el <strong>Grupo Local de Madrid y el Grupo de J&oacute;venes de Som Energia</strong> os invitamos a asistir a la presentaci&oacute;n del video <strong>Autoconsumo en bloques de</p>",
    "published_date": "2026-11-12T09:01:19.431725",
    "more_info_text": null,
    "more_info_url": "",
    "node": 2,
    "published_by": 990
  },
  {
    "id": "4",
    "banner_image": "news/a05a5a50-975a-4dbd-8339-05a938bc5e42.jpg",
    "title": "Te esperamos hoy a las 10:00h en Carne Cruda",
    "short_description": "<p>Hoy 30 de abril no te pierdas el <strong>programa de Carne Cruda</strong>&nbsp;hablando del trabajo digno que promueve la Econom&iacute;a Solidaria.</p>\r\n\r\n<p>Puedes seguirlo a las 10h en:<br />\r\nwww.carnecruda.es<br />\r\n<a href=\"https://www.twitch.tv/carnecrudaradio\" rel=\"nofollow\">www.twitch.tv/carnecrudaradio</a></p>\r\n\r\n<p>&iexcl;Feliz martes!</p>",
    "description": "<p>Hoy 30 de abril no te pierdas el <strong>programa de Carne Cruda</strong>&nbsp;hablando del trabajo digno que promueve la Econom&iacute;a Solidaria.</p>\r\n\r\n<p>Puedes seguirlo a las 10h en:<br />\r\nwww.carnecruda.es<br</p>",
    "published_date": "2024-04-30T06:45:17.428915",
    "more_info_text": "¡Síguelo aquí!",
    "more_info_url": "www.carnecruda.es",
    "node": 2,
    "published_by": null
  },
  {
    "id": "96",
    "banner_image": "news/9c7e5e2f-2ec6-45f4-a232-278474a1130c.jpg",
    "title": "MESticio de invierno: reserva el 10 de diciembre",
    "short_description": "La fiesta con la que la red cierra el año. Jueves 10 de diciembre. Lugar y programa, muy pronto.",
    "description": "<p>Hay una noche al a&ntilde;o en que la red deja las reuniones y se junta a brindar. La llamamos MESticio de invierno y es la fiesta con la que el Mercado Social de Madrid cierra el a&ntilde;o: entidades y socias</p>",
    "published_date": "2026-11-19T11:55:32.057658",
    "more_info_text": "Reserva la fecha",
    "more_info_url": "https://www.mercadosocial.madrid/mesticio-de-invierno-2026/",
    "node": 2,
    "published_by": 1597
  },
  {
    "id": "53",
    "banner_image": "",
    "title": "¡Participa en la actualización de los estatutos del Mercado Social de Madrid!",
    "short_description": "El Mercado Social de Madrid está adaptando sus estatutos a la nueva Ley de Cooperativas de la Comunidad de Madrid y queremos que este proceso sea participativo. Si te interesa sumarte al grupo de trabajo, escríbenos ;)",
    "description": "<p>Como cooperativa, el Mercado Social de Madrid sigue evolucionando para adaptarse a los cambios normativos y fortalecer su modelo de econom&iacute;a social y solidaria. Por eso, estamos trabajando en la</p>",
    "published_date": "2025-02-28T13:28:31.129149",
    "more_info_text": "Si te interesa formar parte, ¡escríbenos!",
    "more_info_url": "coordinacion@mercadosocial.madrid",
    "node": 2,
    "published_by": 990
  },
  {
    "id": "81",
    "banner_image": "news/115e0c4f-ea7e-4618-8bd7-aa30c13b333b.jpg",
    "title": "Plazas infantiles en El Arenero",
    "short_description": "El Arenero, una experiencia de crianza compartida para peques de 1 a 3 años en Arganzuela, tiene 3 plazas disponibles para septiembre.",
    "description": "<p>&nbsp;</p>\r\n\r\n<p>El Arenero, una experiencia de crianza compartida para peques de 1 a 3 a&ntilde;os en Arganzuela, tiene 3 plazas disponibles para septiembre.</p>\r\n\r\n<p>Si te interesa o conoces a familias buscando</p>",
    "published_date": "2026-08-10T10:42:55.801342",
    "more_info_text": "INFÓRMATE",
    "more_info_url": "elarenero.org",
    "node": 2,
    "published_by": 1597
  },
  {
    "id": "2",
    "banner_image": "news/e42ab51a-344c-4926-ad04-7ec711b9f3cb.jpeg",
    "title": "¿Te has reservado la fecha para la asamblea del MESM?",
    "short_description": "<p>Os esperamos el pr&oacute;ximo <strong>s&aacute;bado 1 de junio, a las 10h, en La Villana de Vallekas para celebrar la Asamblea del Mercado Social de Madrid</strong>. Por cuestiones log&iacute;sticas, rellenad <a href=\"https://form.jotform.com/241403907127350\">este formulario</a> qui&eacute;nes vais a asistir a la Asamblea y difundid por todas vuestras entidades y c&iacute;rculos. &iexcl;&iexcl;&iexcl;Os necesitamos m&aacute;s que nunca!!!&nbsp;</p>\r\n\r\n<p>&nbsp;</p>",
    "description": "<p>&iexcl;Buenas tardes!</p>\r\n\r\n<p>Esperamos que est&eacute;s muy bien. Como sabes,&nbsp;<strong>llevamos m&aacute;s de una d&eacute;cada trabajando colectivamente</strong>&nbsp;por la transformaci&oacute;n del modelo</p>",
    "published_date": "2024-05-21T12:27:21.757258",
    "more_info_text": "Registra tu asistencia aquí",
    "more_info_url": "https://form.jotform.com/241403907127350",
    "node": 2,
    "published_by": null
  },
  {
    "id": "19",
    "banner_image": "news/6e7e4dae-aebd-45bc-9f3b-43000a10f31b.jpg",
    "title": "Asamblea Anual Mercado Social de Madrid / REAS Madrid",
    "short_description": "<p style=\"text-align:center\">&iexcl;Buenas tardes! Os recordamos que ma&ntilde;ana, jueves 22 de octubre, a partir de las 16.00 horas, tendr&aacute; lugar nuestra Asamblea Anual. Durante estos &uacute;ltimos d&iacute;as os hemos ido enviando toda la informaci&oacute;n log&iacute;stica para participar en la misma, as&iacute; como los documentos necesarios para poder hacerlo de forma informada. Cualquier consulta o duda que teng&aacute;is de cara a vuestra participaci&oacute;n, no dud&eacute;is en escribirnos a madrid@mercadosocial.net<strong> </strong></p>\r\n\r\n<p style=\"text-align:center\">Tenemos ganas de volver a reencontrarnos, aunque tenga que ser virtualmente. &iexcl;Un abrazo grande y hasta ma&ntilde;ana!</p>",
    "description": "<p style=\"text-align:center\">&iexcl;Buenas tardes! Os recordamos que ma&ntilde;ana, jueves 22 de octubre, a partir de las 16.00 horas, tendr&aacute; lugar nuestra Asamblea Anual. Durante estos &uacute;ltimos d&iacute;as</p>",
    "published_date": "2020-10-21T17:47:25.161992",
    "more_info_text": "Enlace a la sala de videoconferencias",
    "more_info_url": "Enlace: https://bit.ly/2GFwC14",
    "node": 2,
    "published_by": null
  }
]
""".trimIndent()
