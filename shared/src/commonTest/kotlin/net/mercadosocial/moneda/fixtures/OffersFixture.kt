package net.mercadosocial.moneda.fixtures

/**
 * Seven offers from GET api/v2/nodes/{2,1}/offers/?limit=100 (Madrid and Aragón, es), captured from the live API on
 * 2026-11-22, newest first by `published_date` as the API sends them. Descriptions are cut to their first
 * paragraphs; every other field is as received. "Today" in the tests is 2026-11-22.
 *
 * 0. "Jabones Mami" (Madrid): current (ends 2027-11-20), a banner, 10% and a price of 0.0.
 * 1. "La Bezindalla" (Aragón): ended (2026-06-09), 5% and a null price.
 * 2. "Instituto Español de Baubiologie (IEB)" (Aragón): ended; its provider is not in the providers list.
 * 3. "Corio Psicología" (Madrid): current (ends 2029-12-22), 10% and a price of 63.0.
 * 4. "Ocio Alternativo y Sostenible" (Madrid): current, no end date, an empty banner, no discount.
 * 5. "KUADERNOtaller" (Madrid): current, no end date, `title: null` (3 of Madrid's 96 offers have none).
 * 6. "Títeres Sol y Tierra" (Madrid): inactive, a null percentage and a price of 17.0.
 */
val OFFERS_JSON = """
[
  {
    "id": "2b221c9c-0bf0-43f6-a257-f7df5f63b1b2",
    "banner_image": "offers/6809e41f-cc68-41fb-a673-9e947edf1ea1.jpg",
    "provider": {
      "id": "3a08c7ee-4e24-4574-94fc-7253909975ea",
      "name": "Jabones Mami",
      "profile_image": "profiles/9d92e219-0246-44fa-b17b-32c4cbd96847.jpg",
      "webpage_link": "http://www.jabonesmami.com"
    },
    "title": "Descubre la cosmética natural de JABONES MAMI",
    "title_es": "Descubre la cosmética natural de JABONES MAMI",
    "title_eu": null,
    "description": "<p><span style=\"font-size:12pt\">10% de descuento en todas las compras. En la web, con el c&oacute;digo</span></p><p><span style=\"font-size:12.0pt\">MERCADOSOCIAL. En los mercados de productores, indicando que eres socia.</span></p>",
    "description_es": "<p><span style=\"font-size:12pt\">10% de descuento en todas las compras. En la web, con el c&oacute;digo</span></p><p><span style=\"font-size:12.0pt\">MERCADOSOCIAL. En los mercados de productores, indicando que eres socia.</span></p>",
    "description_eu": null,
    "published_date": "2026-11-20T10:09:51.750503",
    "discount_percent": 10.0,
    "discounted_price": 0.0,
    "active": true,
    "begin_date": "2026-11-20",
    "end_date": "2027-11-20"
  },
  {
    "id": "f55354b5-549d-4416-822d-02d844053014",
    "banner_image": "offers/3cb0b201-e312-41d1-b3cf-24016f8df94b.jpg",
    "provider": {
      "id": "a351b464-e326-454c-a07c-cb1f7a86ece1",
      "name": "La Bezindalla, Cooperativa de Iniciativa Social",
      "profile_image": "profiles/9dfc69e2-4dfa-4951-8249-a4b5b64d576f.jpg",
      "webpage_link": "http://www.labezindalla.es"
    },
    "title": "5% descuento en los cursos de la edición primavera 26 \"Escuela la Bezindalla\"",
    "title_es": "5% descuento en los cursos de la edición primavera 26 \"Escuela la Bezindalla\"",
    "title_eu": null,
    "description": "<p><strong>ESCUELA LA BEZINDALLA. SEGUNDA EDICI&Oacute;N: PRIMAVERA 2026</strong></p>",
    "description_es": "<p><strong>ESCUELA LA BEZINDALLA. SEGUNDA EDICI&Oacute;N: PRIMAVERA 2026</strong></p>",
    "description_eu": null,
    "published_date": "2026-03-18T08:47:58.027316",
    "discount_percent": 5.0,
    "discounted_price": null,
    "active": true,
    "begin_date": "2026-03-24",
    "end_date": "2026-06-09"
  },
  {
    "id": "2617e20e-2dce-4e46-8648-2044b49f38d9",
    "banner_image": "offers/b0aa4861-0f38-4959-8121-59b55df8c2d2.jpg",
    "provider": {
      "id": "9873d088-e453-4cde-bc12-2f7cb2cea324",
      "name": "Instituto Español de Baubiologie (IEB)",
      "profile_image": "profiles/75bf5195-d63b-46f0-a8c6-1a4768ff0095.jpg",
      "webpage_link": "https://www.baubiologie.es/"
    },
    "title": "10% descuento en la matricula  de 18ª ed. Curso online de Iniciación a la Bioconstrucción IEB",
    "title_es": "10% descuento en la matricula  de 18ª ed. Curso online de Iniciación a la Bioconstrucción IEB",
    "title_eu": null,
    "description": "<p><strong>18&ordf; edici&oacute;n curso online de&nbsp;&nbsp;Iniciaci&oacute;n a la Bioconstrucci&oacute;n del IEB</strong></p>",
    "description_es": "<p><strong>18&ordf; edici&oacute;n curso online de&nbsp;&nbsp;Iniciaci&oacute;n a la Bioconstrucci&oacute;n del IEB</strong></p>",
    "description_eu": null,
    "published_date": "2024-10-24T11:04:26.834974",
    "discount_percent": 10.0,
    "discounted_price": null,
    "active": true,
    "begin_date": "2025-09-02",
    "end_date": "2025-09-09"
  },
  {
    "id": "9bed3601-9930-4c51-ab4d-80abe0242aa9",
    "banner_image": "offers/0615bd13-cff4-4003-ac1e-10e2f39550f9.jpg",
    "provider": {
      "id": "ac19d07a-d3f8-4f04-bc98-a5534a1aabde",
      "name": "Corio Psicología",
      "profile_image": "entities/1702bd5b-5503-4860-babc-1e567d370965.jpg",
      "webpage_link": "http://www.corio.es"
    },
    "title": "Descuento para socias y consumidoras del MES",
    "title_es": "Descuento para socias y consumidoras del MES",
    "title_eu": null,
    "description": "<p>Si te apetece realizar <strong>psicoterapia</strong> en un espacio que comparta tus <strong>valores </strong>en Corio Psicolog&iacute;a estamos deseando escucharte.</p>",
    "description_es": "<p>Si te apetece realizar <strong>psicoterapia</strong> en un espacio que comparta tus <strong>valores </strong>en Corio Psicolog&iacute;a estamos deseando escucharte.</p>",
    "description_eu": null,
    "published_date": "2023-11-22T12:21:19.023299",
    "discount_percent": 10.0,
    "discounted_price": 63.0,
    "active": true,
    "begin_date": "2023-11-22",
    "end_date": "2029-12-22"
  },
  {
    "id": "b6c6726a-7efb-4eb2-8f06-f0231b26627d",
    "banner_image": "",
    "provider": {
      "id": "223ace62-0ede-45e4-a661-90d8070a7f32",
      "name": "Ocio Alternativo y Sostenible Medinat Mayrit",
      "profile_image": "entities/f71e62fd-2031-4bcb-8b03-c9cf55ea486d.jpg",
      "webpage_link": "https://medinatmayritocioalternativoysostenible.webador.es"
    },
    "title": "Descuento de 7€ para socios consumidores y proveedores",
    "title_es": "Descuento de 7€ para socios consumidores y proveedores",
    "title_eu": null,
    "description": "<p>7&euro; de descuento de manera permanente en todas mis actividades, talleres y eventos para ni&ntilde;os y adultos. S&oacute;lo para socios consumidores y socios proveedores del Mercado Social de Madrid.</p>",
    "description_es": "<p>7&euro; de descuento de manera permanente en todas mis actividades, talleres y eventos para ni&ntilde;os y adultos. S&oacute;lo para socios consumidores y socios proveedores del Mercado Social de Madrid.</p>",
    "description_eu": null,
    "published_date": "2023-06-29T05:37:45.132801",
    "discount_percent": 0.0,
    "discounted_price": 0.0,
    "active": true,
    "begin_date": null,
    "end_date": null
  },
  {
    "id": "ad597142-ab19-495d-ac9c-c5f9125ea041",
    "banner_image": "",
    "provider": {
      "id": "c9b0355c-d415-4630-847c-8dc086d96a26",
      "name": "KUADERNOtaller",
      "profile_image": "entities/205de3ba-27de-46f7-b5ed-f23b4bb68270.jpg",
      "webpage_link": "http://www.kuadernotaller.es"
    },
    "title": null,
    "title_es": null,
    "title_eu": null,
    "description": "<p>Hola a tod@s estamos buscando una persona para un curso de formaci&oacute;n para personas con diversidad funcional, y nos encantar&iacute;a que fuera del mercado social, los requisitos son los siguientes:</p>",
    "description_es": "<p>Hola a tod@s estamos buscando una persona para un curso de formaci&oacute;n para personas con diversidad funcional, y nos encantar&iacute;a que fuera del mercado social, los requisitos son los siguientes:</p>",
    "description_eu": null,
    "published_date": "2021-05-15T16:17:52.700455",
    "discount_percent": 0.0,
    "discounted_price": 0.0,
    "active": true,
    "begin_date": null,
    "end_date": null
  },
  {
    "id": "21709e5d-a523-4315-9485-b11c020fa054",
    "banner_image": "offers/e14da39b-4b41-4001-bfb4-aadf933d8cbe.jpg",
    "provider": {
      "id": "0d583449-d913-42bf-b580-455b28a71b1a",
      "name": "Títeres Sol y Tierra",
      "profile_image": "entities/491eb81c-039c-4acb-a144-b301bf1c2763.jpg",
      "webpage_link": "http://www.solytierra.com"
    },
    "title": "Cuento para niñ@s a partir de 3 años",
    "title_es": "Cuento para niñ@s a partir de 3 años",
    "title_eu": null,
    "description": "<p>Un libro muy cuidado con unas ilustraciones preciosas que sigue las aventuras del peque&ntilde;o Nanuk, un oso polar que se pierde y busca volver a su casa, mientras navega y aprende sobre sus emociones.</p>",
    "description_es": "<p>Un libro muy cuidado con unas ilustraciones preciosas que sigue las aventuras del peque&ntilde;o Nanuk, un oso polar que se pierde y busca volver a su casa, mientras navega y aprende sobre sus emociones.</p>",
    "description_eu": null,
    "published_date": "2020-02-10T13:23:52.781389",
    "discount_percent": null,
    "discounted_price": 17.0,
    "active": false,
    "begin_date": "2020-02-10",
    "end_date": "2021-02-10"
  }
]
"""
