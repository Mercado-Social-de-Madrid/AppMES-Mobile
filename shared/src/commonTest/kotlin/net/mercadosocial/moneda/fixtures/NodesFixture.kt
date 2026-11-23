package net.mercadosocial.moneda.fixtures

import kotlinx.serialization.builtins.ListSerializer
import net.mercadosocial.moneda.features.nodes.data.NodeResponse
import net.mercadosocial.moneda.features.nodes.data.toDomainNode
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.TEST_HOST
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson

/**
 * GET api/v2/nodes/ captured from the live API on 2026-11-20, trimmed to the fields the app reads plus a
 * few it ignores (`name_es`, `takahe_server`…), in the order of the first recording. The server host is
 * replaced by [TEST_HOST]. The last node (id 99, visible = false) is synthetic, to test that hidden nodes
 * are skipped and that blank strings mean "absent". `balance_badge` was added from a recording on 2026-11-21 (U4).
 */
val NODES_JSON = """
[
  {
    "id": 3,
    "name": "Navarra",
    "name_es": "Navarra",
    "name_eu": "Nafarroa",
    "shortname": "nav",
    "balance_badge": "badge/66d8e919-8551-4656-8b20-a6798617956f.png",
    "visible": true,
    "enabled_langs": [
      "es",
      "eu"
    ],
    "banner_image": "node/fbe6d6d8-9c7b-42b5-bb31-a493b13a3ab0.png",
    "preferred_locale": "es",
    "latitude": 42.815551361727,
    "longitude": -1.6644287109375,
    "contact_email": "merkatuak@reasna.org",
    "webpage_link": "https://reasna.org/",
    "info_page_url": "https://$TEST_HOST/3/info",
    "self_register_allowed": false,
    "register_consumer_url": "${TEST_BASE_URL}consumer_register/nav?from_app",
    "register_provider_url": "",
    "member_card_enabled": false,
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/economia.solidaria.reasnavarra",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Fediverso",
        "url": "https://mastodon.eus/@REASna",
        "logo": "logos_redes_sociales/fediverso.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/reasnavarra/",
        "logo": "logos_redes_sociales/instagram.png"
      },
      {
        "name": "Youtube",
        "url": "https://www.youtube.com/@reasnavarra8494",
        "logo": "logos_redes_sociales/youtube.png"
      }
    ],
    "takahe_server": null
  },
  {
    "id": 2,
    "name": "Madrid",
    "name_es": "Madrid",
    "name_eu": null,
    "shortname": "mad",
    "balance_badge": "badge/09902b91-cfec-4e67-8d79-e2f3d73774bf.png",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/9557f166-83cc-45c5-a522-fa69fb0c605c.png",
    "preferred_locale": "es",
    "latitude": 40.4385858670433,
    "longitude": -3.6968994140625,
    "contact_email": "comunicacion@mercadosocial.madrid",
    "webpage_link": "https://www.mercadosocial.madrid/",
    "info_page_url": "https://$TEST_HOST/2/info",
    "self_register_allowed": true,
    "register_consumer_url": "https://gestion.mercadosocial.madrid/accounts/signup/consumer/?from_app=true",
    "register_provider_url": "https://gestion.mercadosocial.madrid/accounts/signup/provider/?from_app=true",
    "member_card_enabled": true,
    "social_profiles": [
      {
        "name": "Youtube",
        "url": "https://www.youtube.com/channel/UCWfYyNJGH-ruUqrsWbYa4Jw",
        "logo": "logos_redes_sociales/youtube.png"
      },
      {
        "name": "X",
        "url": "https://twitter.com/MES_Madrid",
        "logo": "logos_redes_sociales/x.png"
      },
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/MercadoSocialMadrid",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Telegram",
        "url": "https://t.me/mercadosocialmadrid",
        "logo": "logos_redes_sociales/telegram.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/mercadosocialmadrid/?hl=es",
        "logo": "logos_redes_sociales/instagram.png"
      }
    ],
    "takahe_server": null
  },
  {
    "id": 5,
    "name": "La Rioja",
    "name_es": "La Rioja",
    "name_eu": null,
    "shortname": "larioja",
    "balance_badge": "badge/cb365d11-c02e-4ccb-864f-527cc43a7d82.png",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/4fb96dcb-9883-4f22-a77f-66a164270f68.png",
    "preferred_locale": "es",
    "latitude": 42.356318964292285,
    "longitude": -2.5754438280932916,
    "contact_email": "reasrioja@reasnet.com",
    "webpage_link": "https://consumelonuestro.reasrioja.com/",
    "info_page_url": "https://consumelonuestro.reasrioja.com/",
    "self_register_allowed": false,
    "register_consumer_url": "${TEST_BASE_URL}consumer_register/larioja?from_app",
    "register_provider_url": "",
    "member_card_enabled": false,
    "social_profiles": [
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/REASRioja",
        "logo": "logos_redes_sociales/facebook.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/consumelonuestroreasrioja/",
        "logo": "logos_redes_sociales/instagram.png"
      }
    ],
    "takahe_server": null
  },
  {
    "id": 1,
    "name": "Aragón",
    "name_es": "Aragón",
    "name_eu": null,
    "shortname": "ara",
    "balance_badge": "badge/21231595-e0e6-43f6-b109-b4e812e3da44.png",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/a372cdaf-8ca8-4603-9c24-2216f1e285d2.png",
    "preferred_locale": "es",
    "latitude": 41.7449956987296,
    "longitude": -0.922586463723429,
    "contact_email": "info@mercadosocialaragon.net",
    "webpage_link": "https://mercadosocialaragon.net/",
    "info_page_url": "https://$TEST_HOST/1/info",
    "self_register_allowed": true,
    "register_consumer_url": "${TEST_BASE_URL}consumer_register/ara?from_app",
    "register_provider_url": "https://mercadosocialaragon.net/participa-entidad/",
    "member_card_enabled": true,
    "social_profiles": [
      {
        "name": "X",
        "url": "https://twitter.com/MESCoopAragon",
        "logo": "logos_redes_sociales/x.png"
      },
      {
        "name": "Telegram",
        "url": "https://t.me/mercadosocialaragon",
        "logo": "logos_redes_sociales/telegram.png"
      },
      {
        "name": "Instagram",
        "url": "https://www.instagram.com/mercadosocialdearagon",
        "logo": "logos_redes_sociales/instagram.png"
      },
      {
        "name": "Facebook",
        "url": "https://www.facebook.com/MESCoopAragon",
        "logo": "logos_redes_sociales/facebook.png"
      }
    ],
    "takahe_server": null
  },
  {
    "id": 4,
    "name": "Región de Murcia",
    "name_es": "Región de Murcia",
    "name_eu": null,
    "shortname": "mur",
    "balance_badge": "badge/0d7e5ed2-dc7e-4362-80ad-d74899a4d86b.png",
    "visible": true,
    "enabled_langs": [
      "es"
    ],
    "banner_image": "node/ccb80f0c-9252-4bef-9f87-8738bc64f304.png",
    "preferred_locale": "es",
    "latitude": 0.0,
    "longitude": 0.0,
    "contact_email": "reasmurcia@reasnet.com",
    "webpage_link": null,
    "info_page_url": "https://$TEST_HOST/4/info",
    "self_register_allowed": false,
    "register_consumer_url": "${TEST_BASE_URL}consumer_register/mur?from_app",
    "register_provider_url": "",
    "member_card_enabled": false,
    "social_profiles": [],
    "takahe_server": null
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
    "longitude": 0.0,
    "contact_email": "",
    "webpage_link": null,
    "info_page_url": null,
    "self_register_allowed": false,
    "member_card_enabled": true,
    "social_profiles": [],
    "takahe_server": null
  }
]
""".trimIndent()

/** A node of [NODES_JSON] as the app stores it after a sync. */
fun fixtureNode(shortname: String): Node =
    testJson.decodeFromString(ListSerializer(NodeResponse.serializer()), NODES_JSON)
        .first { it.shortname == shortname }
        .toDomainNode(testApiEndpoint.mediaUrl)
