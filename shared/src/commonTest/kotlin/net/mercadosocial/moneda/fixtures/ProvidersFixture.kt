package net.mercadosocial.moneda.fixtures

import net.mercadosocial.moneda.testutil.TEST_BASE_URL

/**
 * GET api/v2/nodes/2/providers/ captured from the live API on 2026-11-21 (Madrid, es), trimmed to eight
 * real entities chosen for their edge cases, in API order, keeping only the fields the list reads (plus
 * the short description), with at most two gallery photos each:
 *
 * 0. "3 Letras PAN": gallery, profile image, active benefit, one category.
 * 1. "Altekio": gallery, no benefit, three categories.
 * 2. "A3CALLES…": empty gallery (`photos: []`), profile image only.
 * 3. "ASOCIACIÓN EMPATIA": no gallery (`null`), blank profile image, no categories.
 * 4. "Barainca…": inactive (`is_active: false`).
 * 5. "Biolibere…": **edited** — a `balance_url` (no Madrid entity has one) and an unknown category id appended.
 * 6. "Anarres": **edited** — a benefit with `active: false` (none in the live data).
 * 7. "12coop": no images, a benefit, no categories.
 */
val PROVIDERS_JSON = """
[
  {
    "id": "de76c906-0f10-41ff-a6fc-195c8061e04d",
    "name": "3 Letras PAN",
    "categories": [
      "49945271-0027-4358-bf25-e815d741b581"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/2ca4e731-97e6-4766-9a43-80c20037ae11.jpeg"
        },
        {
          "order": 1,
          "title": null,
          "photo": "photos/a2f04c89-17e1-416b-8961-a054ad1f1f85.jpeg"
        }
      ]
    },
    "profile_image": "entities/3e56b6d2-a0ba-4082-813f-d9bc5b056810.jpg",
    "benefit": {
      "id": 26,
      "active": true,
      "benefit_for_members": "5% en panes y productos",
      "in_person": false,
      "online": true
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4669149958051,
    "longitude": -3.72404336929321,
    "short_description": ""
  },
  {
    "id": "90d12d3c-b050-49ea-b9d0-50481d76d89f",
    "name": "Altekio",
    "categories": [
      "ff6634e7-7de1-46f6-b856-3c43f24c4dbe",
      "bb08f00e-9ae0-4d0f-b450-0039baafbb64",
      "44b5f83c-3bd6-484d-8516-52f0fce574b6"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/746047d4-8d2c-41bc-be77-0da5f6c8f3f6.jpg"
        },
        {
          "order": 1,
          "title": null,
          "photo": "photos/97d2772b-af8f-4496-8122-a3e4700107ba.jpg"
        }
      ]
    },
    "profile_image": "entities/fc149d39-ea14-4c2e-a5b3-ebd255172050.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4046486778,
    "longitude": -3.70379805565,
    "short_description": null
  },
  {
    "id": "6e64d4e3-f61a-45bb-a82c-479faa6b2846",
    "name": "A3CALLES Cuidados en territorio S.C.M",
    "categories": [
      "44b5f83c-3bd6-484d-8516-52f0fce574b6",
      "11d9f206-e792-403f-85ed-04536bdae20e",
      "08f79561-d6bd-4753-b51e-a057959cf112"
    ],
    "gallery": {
      "title": null,
      "photos": []
    },
    "profile_image": "entities/edca5778-7a4e-4119-b63a-9961af012be3.jpeg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4825847701251,
    "longitude": -3.36419820785522,
    "short_description": null
  },
  {
    "id": "54818667-56cd-4d54-a803-234bb461d264",
    "name": "ASOCIACIÓN EMPATIA",
    "categories": [],
    "gallery": null,
    "profile_image": "",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.421035412618295,
    "longitude": -3.7083470821380615,
    "short_description": "En la Asociación Empatía trabajamos para transformar la relación entre las personas y los animales, promoviendo una s..."
  },
  {
    "id": "1f1bd44f-f78e-401e-8866-c284b9538d37",
    "name": "Barainca Servicios Fiscales",
    "categories": [
      "83d97ae0-538e-43d5-908e-d30b77c4405a"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/399dc39e-e65c-4c25-99d2-62bb3a7799dd.jpeg"
        }
      ]
    },
    "profile_image": "entities/5452d91e-a080-498f-b1e8-5a857143f6d5.jpeg",
    "benefit": null,
    "balance_url": null,
    "is_active": false,
    "latitude": 40.4825847701251,
    "longitude": -3.36419820785522,
    "short_description": ""
  },
  {
    "id": "2cbf043f-66ba-4ef5-ad18-68bb7f43f35f",
    "name": "Biolibere Supermercado Cooperativo",
    "categories": [
      "49945271-0027-4358-bf25-e815d741b581",
      "bb08f00e-9ae0-4d0f-b450-0039baafbb64",
      "00000000-0000-0000-0000-000000000000"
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
        }
      ]
    },
    "profile_image": "entities/e43470a6-7333-4ee8-8c9b-de96cad8114f.jpg",
    "benefit": {
      "id": 36,
      "active": true,
      "benefit_for_members": "7% de descuento sin necesidad de pagar los 50€ de capital social ni los 30€ de cuota anual",
      "in_person": false,
      "online": true
    },
    "balance_url": "${TEST_BASE_URL}2/balance/00042",
    "is_active": true,
    "latitude": 40.3253237635526,
    "longitude": -3.71830344200134,
    "short_description": null
  },
  {
    "id": "c0a7aef9-8b21-41c9-8f1f-cb63fa5212e0",
    "name": "Anarres",
    "categories": [
      "3971d5d9-4d65-4cf8-8111-9348494a1b14",
      "756de96f-be8b-4b12-abd8-c2066a06eb38"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/c1e54c46-fde9-424f-85d8-c88a58a597a7.jpg"
        }
      ]
    },
    "profile_image": "entities/14c79839-caf6-4eb2-9872-691c0e407bb8.jpg",
    "benefit": {
      "id": 999,
      "active": false,
      "benefit_for_members": "<p>5% de descuento.</p>",
      "in_person": true,
      "online": false
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4827724587973,
    "longitude": -3.36434304714203,
    "short_description": ""
  },
  {
    "id": "4867d33b-c001-4e9f-a814-9c3e92e9b71e",
    "name": "12coop",
    "categories": [],
    "gallery": {
      "title": null,
      "photos": []
    },
    "profile_image": "",
    "benefit": {
      "id": 25,
      "active": true,
      "benefit_for_members": "<p>Por cada caja de aceite que compres, el beneficio comercial (12&euro;) se convertir&aacute; en un descuento.</p>",
      "in_person": false,
      "online": true
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.416878696191716,
    "longitude": -3.7034580527943173,
    "short_description": null
  }
]
""".trimIndent()

/**
 * GET api/v2/nodes/2/providers/?search=pan captured on 2026-11-21 (Madrid, es), trimmed to five of the 35
 * results, in server order: an exact match, an inactive exact match, a semantic match with level "medium",
 * one with level "low", and one without match information (`similarity: null`).
 */
val PROVIDERS_SEARCH_JSON = """
[
  {
    "id": "be8f57a1-57ba-4e7c-9da7-c01742ccb7be",
    "name": "Librecoop",
    "categories": [
      "756de96f-be8b-4b12-abd8-c2066a06eb38"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 1,
          "title": null,
          "photo": "photos/99c353e3-951b-443d-8a41-12fa2c2fcc39.jpg"
        },
        {
          "order": 2,
          "title": null,
          "photo": "photos/2b4145c6-4f24-4c0c-8cdb-b7a4faca862b.jpg"
        }
      ]
    },
    "profile_image": "profiles/018289ee-3606-4343-9ed3-34fa674f2f20.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4098404206836,
    "longitude": -3.69993567466736,
    "short_description": "Software libre para el cambio social",
    "exact_match": true,
    "similarity": 0.6770637783043225,
    "similarity_level": "low"
  },
  {
    "id": "74899bd6-1d8b-478a-9a9c-8cc4de8e2d70",
    "name": "Pan Colectivo",
    "categories": [
      "49945271-0027-4358-bf25-e815d741b581"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 1,
          "title": null,
          "photo": "photos/94f0f36b-8c0a-4208-8811-cfc4aa2663a3.jpg"
        }
      ]
    },
    "profile_image": "entities/16838dcd-c402-4b51-9811-d75507658759.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": false,
    "latitude": 41.0980759199,
    "longitude": -3.75711745939,
    "short_description": "",
    "exact_match": true,
    "similarity": 0.7411453723697901,
    "similarity_level": "low"
  },
  {
    "id": "aa70d895-4042-4c05-a713-79d1493ba957",
    "name": "Sirem Wild",
    "categories": [
      "493a39f5-bb53-4a32-b032-d1763519638b",
      "c359bbfc-5867-4357-8a63-a3778fd5b779"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 1,
          "title": null,
          "photo": "photos/68836c7d-a15a-4c79-ae3e-17b494d6ef20.jpg"
        },
        {
          "order": 2,
          "title": null,
          "photo": "photos/9c99f20d-5d80-4440-9180-07c035009eeb.jpg"
        }
      ]
    },
    "profile_image": "entities/597e4540-db9e-4cd7-b253-9c5a6833ea7a.jpeg",
    "benefit": {
      "id": 83,
      "active": true,
      "benefit_for_members": "10% de descuento en las compras que realices desde su web",
      "in_person": false,
      "online": true
    },
    "balance_url": null,
    "is_active": true,
    "latitude": 40.69269026927012,
    "longitude": -4.026825645496032,
    "short_description": "Sirem Wild: Arte, Diseño y Naturaleza",
    "exact_match": false,
    "similarity": 0.5739622058911741,
    "similarity_level": "medium"
  },
  {
    "id": "dd15beeb-3640-4de9-b5ca-dcc6dc926c6f",
    "name": "Hola Por Qué",
    "categories": [
      "493a39f5-bb53-4a32-b032-d1763519638b",
      "c359bbfc-5867-4357-8a63-a3778fd5b779"
    ],
    "gallery": {
      "title": null,
      "photos": [
        {
          "order": 0,
          "title": null,
          "photo": "photos/e7006867-ea57-4e1b-a7a9-6d53564ad133.jpg"
        }
      ]
    },
    "profile_image": "entities/64d0d340-96ba-4971-b44a-51b7ef4cba8d.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.3910894373,
    "longitude": -3.73244404793,
    "short_description": "Serigrafía y gráfica artesanal.",
    "exact_match": false,
    "similarity": 0.6399244301931779,
    "similarity_level": "low"
  },
  {
    "id": "5aae79c1-55ab-4e80-af9f-0927571d0e87",
    "name": "Agresta",
    "categories": [
      "83d97ae0-538e-43d5-908e-d30b77c4405a"
    ],
    "gallery": {
      "title": null,
      "photos": []
    },
    "profile_image": "entities/454572d9-c6b7-4f12-910b-c62724d70b9e.jpg",
    "benefit": null,
    "balance_url": null,
    "is_active": true,
    "latitude": 40.4825847701251,
    "longitude": -3.36419820785522,
    "short_description": "",
    "exact_match": false,
    "similarity": null,
    "similarity_level": null
  }
]
""".trimIndent()
