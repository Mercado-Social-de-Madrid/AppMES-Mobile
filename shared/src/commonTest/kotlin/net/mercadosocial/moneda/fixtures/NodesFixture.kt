package net.mercadosocial.moneda.fixtures

/**
 * GET api/v2/nodes/ captured from the live API on 2026-11-20, trimmed to the fields the app reads plus a
 * few it ignores. The last node (id 99, visible = false) is synthetic, to test that hidden nodes are skipped.
 */
val NODES_JSON = """
[
  {
    "id": 3,
    "name": "Navarra",
    "name_es": "Navarra",
    "name_eu": "Nafarroa",
    "shortname": "nav",
    "visible": true,
    "enabled_langs": [
      "es",
      "eu"
    ],
    "banner_image": "node/fbe6d6d8-9c7b-42b5-bb31-a493b13a3ab0.png",
    "preferred_locale": "es",
    "latitude": 42.815551361727,
    "longitude": -1.6644287109375
  },
  {
    "id": 2,
    "name": "Madrid",
    "name_es": "Madrid",
    "name_eu": null,
    "shortname": "mad",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/9557f166-83cc-45c5-a522-fa69fb0c605c.png",
    "preferred_locale": "es",
    "latitude": 40.4385858670433,
    "longitude": -3.6968994140625
  },
  {
    "id": 5,
    "name": "La Rioja",
    "name_es": "La Rioja",
    "name_eu": null,
    "shortname": "larioja",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/4fb96dcb-9883-4f22-a77f-66a164270f68.png",
    "preferred_locale": "es",
    "latitude": 42.356318964292285,
    "longitude": -2.5754438280932916
  },
  {
    "id": 1,
    "name": "Aragón",
    "name_es": "Aragón",
    "name_eu": null,
    "shortname": "ara",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/a372cdaf-8ca8-4603-9c24-2216f1e285d2.png",
    "preferred_locale": "es",
    "latitude": 41.7449956987296,
    "longitude": -0.922586463723429
  },
  {
    "id": 4,
    "name": "Región de Murcia",
    "name_es": "Región de Murcia",
    "name_eu": null,
    "shortname": "mur",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/ccb80f0c-9252-4bef-9f87-8738bc64f304.png",
    "preferred_locale": "es",
    "latitude": 0.0,
    "longitude": 0.0
  },
  {
    "id": 99,
    "name": "Hidden test node",
    "name_es": "Hidden test node",
    "name_eu": null,
    "shortname": "hid",
    "visible": false,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "",
    "preferred_locale": "es",
    "latitude": 0.0,
    "longitude": 0.0
  }
]
""".trimIndent()
