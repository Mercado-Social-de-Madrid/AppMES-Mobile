package net.mercadosocial.moneda.fixtures

import net.mercadosocial.moneda.testutil.TEST_BASE_URL

/**
 * Six entities from GET api/v2/nodes/{2,1}/providers/ (Madrid and Aragón, es), captured from the live API on
 * 2026-11-21, with every field the detail reads, trimmed: at most 3 photos, 2 offers and 3 social profiles each,
 * descriptions cut to two paragraphs, services to one. Personal and administrative fields (`cif`, `member_id`,
 * `owner`, `registration_date`…) and the `*_es` / `*_eu` copies are left out; `legal_form` stays as a field the
 * app ignores.
 *
 * 0. "Crudo" (Madrid): HTML texts with entities, identical benefit texts, an e-mail benefit link, offers with no
 *    end date and expired. **Edited**: two offers appended, one ending 2099-12-31 and one inactive.
 * 1. "ASEGURADOS SOLIDARIOS" (Madrid): different benefit texts, a discount code, a URL link for members.
 *    **Edited**: the entities link and the e-mail (a person's address) replaced by `seguros@example.org`.
 * 2. "Biolibere…" (Madrid): `includes_intercoop_members: false`, a blank entities text, one expired offer.
 *    **Edited**: the entities link replaced by `Pregunta en tienda` (an invalid link).
 * 3. "2+DOS…" (Aragón): a balance URL, a phone field with two numbers.
 * 4. "REAS Aragón": a balance URL, no benefit, a website with a doubled scheme (`http://https://…`).
 * 5. "Agencia Contentos" (Madrid): a bare-domain website (`www.…`), no gallery photos, no benefit.
 */
val PROVIDER_DETAILS_JSON = """
[
  {
    "id": "72cd9665-b000-4630-a07e-f2a4fba2cf3f",
    "name": "Crudo",
    "categories": [
      "493a39f5-bb53-4a32-b032-d1763519638b",
      "b9f162cc-025b-458a-8682-f3e8216c3561",
      "c359bbfc-5867-4357-8a63-a3778fd5b779"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/3f71814a-a9f2-4c2a-a2db-3caad74a7037.jpg"
        },
        {
          "order": 1,
          "title": null,
          "photo": "photos/b463c92c-d0c3-4cc1-b848-0de662bc839b.jpg"
        },
        {
          "order": 2,
          "title": null,
          "photo": "photos/9d19af7d-0e50-4619-a053-44b4a6bc4c8c.jpg"
        }
      ]
    },
    "profile_image": "entities/4063bfa8-1ad3-4746-9c17-09bede99f6e8.jpg",
    "benefit": {
      "id": 45,
      "active": true,
      "benefit_for_members": "<p>10% de descuento en los encargos de serigraf&iacute;a ecol&oacute;gica</p>",
      "benefit_for_entities": "<p>10% de descuento en los encargos de serigraf&iacute;a ecol&oacute;gica</p>",
      "in_person": false,
      "online": true,
      "includes_intercoop_members": true,
      "discount_code": null,
      "discount_link_members": "crudosostenible@gmail.com",
      "discount_link_entities": "crudosostenible@gmail.com",
      "discount_link_text": "Solicitar descuento"
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.3915469207847,
    "longitude": -3.73152134198353,
    "short_description": "Crudo se sitúa ahora en el barrio de Comillas, construyendo un nuevo proyecto de serigrafía, La Estampida",
    "description": "<p>Serigraf&iacute;a. Encargos personalziados.</p>\r\n\r\n<p>Ropa ecol&oacute;gica y serigraf&iacute;a tradicional. Venta de ropa y materiales serigraf&iacute;a, encargos personalizados, talleres iniciaci&oacute;n serigraf&iacute;a textil.</p>",
    "services": "<p>Serigraf&iacute;a textil, serigraf&iacute;a en papel, serigraf&iacute;a en diferentes soportes (madera, pl&aacute;stico, v&iacute;drio...)</p>",
    "email": "crudosostenible@gmail.com",
    "phone_number": null,
    "webpage_link": "https://proyectocrudo.com/",
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/crudosostenible/",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/crudo_ropa/",
        "logo": "logos_redes_sociales/instagram.png"
      }
    ],
    "offers": [
      {
        "id": "e232896d-7faa-467c-887a-f9d53402f287",
        "banner_image": "",
        "provider": {
          "id": "72cd9665-b000-4630-a07e-f2a4fba2cf3f",
          "name": "Crudo"
        },
        "title": "Ropa ecológica",
        "published_date": "2020-04-16T13:05:36.202324",
        "active": true,
        "begin_date": null,
        "end_date": null
      },
      {
        "id": "f880bd1f-c589-425f-9934-475b14970605",
        "banner_image": "offers/99fc0dbf-8cb2-4126-be76-b607231d05bc.jpg",
        "provider": {
          "id": "72cd9665-b000-4630-a07e-f2a4fba2cf3f",
          "name": "Crudo"
        },
        "title": "Encargos personalizados serigrafía ecológica",
        "published_date": "2019-03-06T11:47:45.407878",
        "active": true,
        "begin_date": "2023-07-31",
        "end_date": "2024-07-31"
      },
      {
        "id": "00000000-0000-0000-0000-0000000000a1",
        "banner_image": "offers/edited-future.jpg",
        "provider": {
          "id": "72cd9665-b000-4630-a07e-f2a4fba2cf3f",
          "name": "Crudo"
        },
        "title": "Oferta futura (editada)",
        "published_date": "2026-11-01T10:00:00",
        "active": true,
        "begin_date": "2026-11-01",
        "end_date": "2099-12-31"
      },
      {
        "id": "00000000-0000-0000-0000-0000000000a2",
        "banner_image": null,
        "provider": {
          "id": "72cd9665-b000-4630-a07e-f2a4fba2cf3f",
          "name": "Crudo"
        },
        "title": "Oferta inactiva (editada)",
        "published_date": "2026-11-01T10:00:00",
        "active": false,
        "begin_date": "2026-11-01",
        "end_date": "2099-12-31"
      }
    ],
    "legal_form": null
  },
  {
    "id": "af0606c3-acaa-4b8d-aaa7-9b8bee56d58c",
    "name": "ASEGURADOS SOLIDARIOS",
    "categories": [
      "31aa5a50-9b5e-45c0-a2c8-8338bf87287c"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/d6f1ddb0-81b5-430e-a5ea-0f0f5eee2d4d.jpg"
        }
      ]
    },
    "profile_image": "entities/3ce3cf60-f3b7-43cc-a1d2-c5a308ea9f86.jpg",
    "benefit": {
      "id": 33,
      "active": true,
      "benefit_for_members": "<p>10% descuento en seguros de viaje</p>",
      "benefit_for_entities": "<p><strong>20% de descuento </strong>en seguros de<strong>&nbsp;</strong>responsabilidad civil, directivos, accidentes voluntariado o participantes, multirriesgo de instalaciones, etc.</p>",
      "in_person": false,
      "online": true,
      "includes_intercoop_members": true,
      "discount_code": "PROMOVIAJES",
      "discount_link_members": "https://www.aseguradossolidarios.com/seguros-viaje/",
      "discount_link_entities": "seguros@example.org",
      "discount_link_text": "Solicitar descuento"
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.41686919796515,
    "longitude": -3.703740895180215,
    "short_description": "",
    "description": "<p>En Asegurados Solidarios somos especialistas en seguros para el sector de la econom&iacute;a social y solidaria, el mundo asociativo y las empresas sociales.</p>\r\n\r\n<p>Apostamos por la gesti&oacute;n integral de seguros &eacute;ticos y solidarios a trav&eacute;s de los servicios de consultor&iacute;a y corredur&iacute;a. Las aseguradoras con las que trabajamos tienen el sello EthSI (Ethical and Solidarity Based Insurance). Los seguros &eacute;ticos fomentan y aplican los valores de mutualidad, transparencia y equidad en el d&iacute;a a d&iacute;a de la propia compa&ntilde;&iacute;a y dentro del sector asegurador.</p>",
    "services": null,
    "email": "seguros@example.org",
    "phone_number": null,
    "webpage_link": "https://www.aseguradossolidarios.com/",
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/AseguradosSolidarios/",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "X",
        "url": "https://twitter.com/SegurSolidarios",
        "logo": "logos_redes_sociales/x.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/asegurados_solidarios",
        "logo": "logos_redes_sociales/instagram.png"
      }
    ],
    "offers": [],
    "legal_form": ""
  },
  {
    "id": "2cbf043f-66ba-4ef5-ad18-68bb7f43f35f",
    "name": "Biolibere Supermercado Cooperativo",
    "categories": [
      "49945271-0027-4358-bf25-e815d741b581",
      "bb08f00e-9ae0-4d0f-b450-0039baafbb64"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/b0b3f0d8-46e3-4864-873e-3c925fdcfe7d.jpg"
        },
        {
          "order": 1,
          "title": null,
          "photo": "photos/19083ee6-2999-4411-9979-371e014ab33a.jpg"
        },
        {
          "order": 2,
          "title": null,
          "photo": "photos/7d846ddc-d6ec-4bd7-bbb5-0685308fa215.jpg"
        }
      ]
    },
    "profile_image": "entities/e43470a6-7333-4ee8-8c9b-de96cad8114f.jpg",
    "benefit": {
      "id": 36,
      "active": true,
      "benefit_for_members": "7% de descuento sin necesidad de pagar los 50€ de capital social ni los 30€ de cuota anual",
      "benefit_for_entities": "",
      "in_person": false,
      "online": true,
      "includes_intercoop_members": false,
      "discount_code": "",
      "discount_link_members": "info@biolibere.es",
      "discount_link_entities": "Pregunta en tienda",
      "discount_link_text": "Solicitar descuento"
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.3253237635526,
    "longitude": -3.71830344200134,
    "short_description": null,
    "description": "<p>Facilitamos el consumo de productos ecol&oacute;gicos a un coste razonable apoyando a productores locales respetuosos con el medio ambiente.</p>\r\n\r\n<p>Adem&aacute;s de ofrecer productos locales, org&aacute;nicos y sostenibles, realizamos actividades de concienciaci&oacute;n para un consumo responsable.</p>",
    "services": null,
    "email": "info@biolibere.es",
    "phone_number": "619991900",
    "webpage_link": "http://www.biolibere.es",
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/biolibere.es/",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/biolibere/?hl=es",
        "logo": "logos_redes_sociales/instagram.png"
      },
      {
        "name": "Telegram",
        "url": "https://t.me/Canalbiolibere",
        "logo": "logos_redes_sociales/telegram.png"
      }
    ],
    "offers": [
      {
        "id": "33771baa-ead6-41ce-b39d-4aa75950e8d9",
        "banner_image": "offers/4fc26914-d63c-4c15-a4f1-4068a74a8fd8.jpeg",
        "provider": {
          "id": "2cbf043f-66ba-4ef5-ad18-68bb7f43f35f",
          "name": "Biolibere Supermercado Cooperativo"
        },
        "title": "El jabón más antiguo del mundo..para ti, para regalar..para disfrutar!",
        "published_date": "2020-10-04T12:01:58.854781",
        "active": true,
        "begin_date": "2020-10-11",
        "end_date": "2020-10-25"
      }
    ],
    "legal_form": null
  },
  {
    "id": "f5b09243-709b-4d58-a86b-424dcca95149",
    "name": "2+DOS. Diseño Gráfico",
    "categories": [
      "8d528754-4d1f-499f-9b80-981628f7e207"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 1,
          "title": null,
          "photo": "photos/236725a0-ef36-4638-9eb6-46e9b14e8fdf.jpg"
        },
        {
          "order": 2,
          "title": null,
          "photo": "photos/9f2702fb-2d3d-4d86-a36e-1d983b4eb0d7.jpg"
        },
        {
          "order": 3,
          "title": null,
          "photo": "photos/45d34bd4-8c37-4096-9a4b-4f75bc1bcce5.jpg"
        }
      ]
    },
    "profile_image": "profiles/7bfe051e-0404-4ea9-b308-7f21686ae195.jpg",
    "benefit": {
      "id": 7,
      "active": true,
      "benefit_for_members": "<p>10% de descuento en todos los servicios.</p>",
      "benefit_for_entities": "<p>10% de descuento en todos los servicios.</p>",
      "in_person": true,
      "online": true,
      "includes_intercoop_members": true,
      "discount_code": null,
      "discount_link_members": null,
      "discount_link_entities": null,
      "discount_link_text": "Solicitar descuento"
    },
    "balance_url": "${TEST_BASE_URL}1/balance/00099",
    "is_active": true,
    "latitude": 40.1692283372701,
    "longitude": -0.61912444662891,
    "short_description": "Servicios de diseño gráfico, diseño editorial, diseño web e ilustración",
    "description": "<p style=\"text-align:justify\">2+dos es un proyecto colaborativo que ofrece una amplia riqueza de estilos y soportes gr&aacute;ficos en el campo del dise&ntilde;o gr&aacute;fico, la ilustraci&oacute;n, identidad corporativa y el dise&ntilde;o web.<br />\r\nApostamos por el <em><strong>dise&ntilde;o social y &eacute;tico dentro de nuestro campo laboral.</strong></em></p>",
    "services": "<p>_ Dise&ntilde;o gr&aacute;fico.<br />\r\n_ Ilustraci&oacute;n.<br />\r\n_ Dise&ntilde;o web.<br />\r\n_ Identidad corporativa.<br />\r\n_ Dise&ntilde;o editorial.</p>",
    "email": "creativas@dosmasdos.info",
    "phone_number": "645 61 87 59 / 607 94 08",
    "webpage_link": "http://www.dosmasdos.info",
    "social_profiles": [
      {
        "name": "X",
        "url": "https://twitter.com/2masdos_design",
        "logo": "logos_redes_sociales/x.png"
      },
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/dosmasdos.disenografico",
        "logo": "logos_redes_sociales/facebook.png"
      }
    ],
    "offers": [],
    "legal_form": null
  },
  {
    "id": "78748ac6-5aef-4948-a402-f765f17ff581",
    "name": "REAS Aragón",
    "categories": [
      "69bbbe87-90b6-4b96-9084-ffc5c5ff95ce",
      "058aa493-4d9d-4c17-a4be-e2208403e474",
      "c07707ac-b699-40cf-952e-291b54cd91de"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/dd01db56-5515-4ea8-842f-cceb0318c9f5.jpg"
        },
        {
          "order": 1,
          "title": null,
          "photo": "photos/8d433f9f-bb0f-48c7-a5b3-a77a2b95dae2.jpg"
        }
      ]
    },
    "profile_image": "profiles/1020a98b-23c3-4cf0-b01c-3daaaae6f89a.jpg",
    "benefit": null,
    "balance_url": "${TEST_BASE_URL}1/balance/00139",
    "is_active": true,
    "latitude": 41.65597024047504,
    "longitude": -0.8892903888744957,
    "short_description": "Red de Economía Alternativa y Solidaria de Aragón",
    "description": "<p style=\"text-align:justify\">La Red de Econom&iacute;a Alternativa y Solidaria de Arag&oacute;n agrupa a <strong>33 entidades y m&aacute;s de 300 personas alrededor de los principios b&aacute;sicos de la Econom&iacute;a Social y Solidaria.&nbsp;</strong>Hacemos Econom&iacute;a Solidaria cuando reflexionamos sobre el modelo de consumo, cuando desarrollamos redes de intercambio alejadas del lucro o cuando situamos a las personas por delante del desarrollo empresarial.</p>",
    "services": "<p>_ Promoci&oacute;n de la Econom&iacute;a Solidaria en Jornadas, Charlas, Talleres.<br />\r\n_ Promoci&oacute;n, formaci&oacute;n y acompa&ntilde;amiento del emprendimiento colectivo y cooperativismo.<br />\r\n_ Consultor&iacute;a en innovaci&oacute;n social para proyectos.<br />\r\n_ Promoci&oacute;n del Mercado Social de Arag&oacute;n.<br />\r\n_ Promoci&oacute;n de la Finanzas &Eacute;ticas.<br />\r\n_ Promoci&oacute;n de la Contrataci&oacute;n Publica Responsable.<br />\r\n_ Participaci&oacute;n en redes de impulso y promoci&oacute;n de la Econom&iacute;a Social y Solidaria</p>",
    "email": "reasaragon@reasnet.com",
    "phone_number": "622485970",
    "webpage_link": "http://https://reasaragon.net/",
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "http://facebook.com/reas.aragon",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/reasaragon/",
        "logo": "logos_redes_sociales/instagram.png"
      },
      {
        "name": "X",
        "url": "http://twitter.com/REAS_aragon",
        "logo": "logos_redes_sociales/x.png"
      }
    ],
    "offers": [],
    "legal_form": null
  },
  {
    "id": "68cd7888-2ded-4d16-8e2e-c74fe4f13240",
    "name": "Agencia Contentos",
    "categories": [
      "3971d5d9-4d65-4cf8-8111-9348494a1b14"
    ],
    "gallery": {
      "title": null,
      "photos": []
    },
    "profile_image": "profiles/0a30f38e-2aad-4900-a8fd-01662166db56.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4817483250969,
    "longitude": -3.38042289018631,
    "short_description": "Agencia creativa de diseño gráfico y audiovisual.",
    "description": "<p>Contentos es una agencia creativa dedicada al dise&ntilde;o y la comunicaci&oacute;n para eventos, as&iacute; como a la creaci&oacute;n y difusi&oacute;n de campa&ntilde;as de comunicaci&oacute;n. Nuestro proceso abarca tanto la realizaci&oacute;n audiovisual (producci&oacute;n, motion graphics,...) como el dise&ntilde;o gr&aacute;fico.</p>",
    "services": "<p>Motion graphics</p>",
    "email": "hola@agenciacontentos.com",
    "phone_number": "656352171",
    "webpage_link": "www.agenciacontentos.com",
    "social_profiles": [
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/contentos__/",
        "logo": "logos_redes_sociales/instagram.png"
      }
    ],
    "offers": [],
    "legal_form": null
  }
]
"""
