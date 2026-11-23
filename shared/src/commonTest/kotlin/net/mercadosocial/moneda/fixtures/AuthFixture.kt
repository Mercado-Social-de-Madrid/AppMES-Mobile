package net.mercadosocial.moneda.fixtures

/*
 * Login and profile responses captured on 2026-11-23 from the TEST server (not the live one) with its test accounts,
 * then sanitized: every personal value (names, e-mails, NIF/CIF, member ids, addresses, the entity's texts) is a
 * placeholder and the token is `TEST_API_KEY`. Field names, types and nulls are as received.
 */

/** POST login/ for a person (HTTP 200). */
val LOGIN_PERSON_JSON = """
{
  "success": true,
  "data": {
    "api_key": "TEST_API_KEY",
    "user_id": 8,
    "type": "person",
    "entity": null,
    "person": {
      "id": "191ed021-38dc-45f9-ad68-cdaa0cd93fdd",
      "member_id": "1234",
      "city": "Ciudad",
      "email": "persona@example.org",
      "inactive": false,
      "is_active": true,
      "address": "Calle Ejemplo 1",
      "profile_image": "",
      "profile_thumbnail": "",
      "name": "Persona",
      "surname": "De Prueba",
      "is_guest_account": false,
      "is_intercoop": false,
      "fav_entities": [],
      "nif": "00000000T"
    }
  }
}
"""

/** POST login/ for an entity (HTTP 200). */
val LOGIN_ENTITY_JSON = """
{
  "success": true,
  "data": {
    "api_key": "TEST_API_KEY",
    "user_id": 22,
    "type": "entity",
    "entity": {
      "id": "f87a00fe-2147-4e18-b3e1-ef8b6d31f4b3",
      "member_id": null,
      "city": "Ciudad",
      "email": "entidad@example.org",
      "inactive": false,
      "is_active": true,
      "address": "",
      "profile_image": "profiles/example.jpg",
      "profile_thumbnail": "profiles/example_thumb.jpg",
      "hidden": false,
      "cif": "F00000000",
      "name": "Entidad de Prueba"
    },
    "person": null
  }
}
"""

/** **Synthetic**: [LOGIN_PERSON_JSON] with `is_guest_account: true` and the legacy `expiration_date` (no test guest account). */
val LOGIN_GUEST_JSON = LOGIN_PERSON_JSON
    .replace("\"is_guest_account\": false,", "\"is_guest_account\": true,\n      \"expiration_date\": \"2027-01-31\",")

/** **Synthetic**: [LOGIN_PERSON_JSON] for an inactive member (`inactive: true`, `is_active: false`; no inactive test account). */
val LOGIN_INACTIVE_JSON = LOGIN_PERSON_JSON
    .replace("\"inactive\": false,", "\"inactive\": true,")
    .replace("\"is_active\": true,", "\"is_active\": false,")

/** **Synthetic**: [LOGIN_PERSON_JSON] without either active flag (the legacy app then counted the member as active). */
val LOGIN_NO_ACTIVE_FLAGS_JSON = LOGIN_PERSON_JSON
    .replace("\n      \"inactive\": false,", "")
    .replace("\n      \"is_active\": true,", "")

/** **Synthetic**: [LOGIN_PERSON_JSON] for a person in an intercooperation agreement. */
val LOGIN_INTERCOOP_JSON = LOGIN_PERSON_JSON.replace("\"is_intercoop\": false,", "\"is_intercoop\": true,")

/** **Synthetic**: [LOGIN_PERSON_JSON] with `member_id: null` (as the test entity sends it). */
val LOGIN_NO_MEMBER_ID_JSON = LOGIN_PERSON_JSON.replace("\"member_id\": \"1234\",", "\"member_id\": null,")

/** POST login/ with a wrong password (HTTP 400). */
const val LOGIN_WRONG_PASSWORD_JSON = """{"non_field_errors": ["No puede iniciar sesión con las credenciales proporcionadas."]}"""

/** POST login/ for an unknown account on the live server (HTTP 404, probed with a made-up address). */
const val LOGIN_UNKNOWN_USER_JSON = """{"error": "Usuario no encontrado."}"""

/** GET consumer/ (HTTP 200): the person's profile. No guest fields; `favorites`, not `fav_entities`. */
val PERSON_PROFILE_JSON = """
{
  "id": "191ed021-38dc-45f9-ad68-cdaa0cd93fdd",
  "cif": "F00000000",
  "email": "persona@example.org",
  "node": 1,
  "member_id": "1234",
  "owner": 8,
  "is_active": true,
  "last_updated": null,
  "registration_date": "2025-02-18",
  "name": "Persona",
  "surname": "De Prueba",
  "nif": "00000000T",
  "profile_image": "",
  "profile_thumbnail": "",
  "phone_number": null,
  "address": "Calle Ejemplo 1",
  "city": "Ciudad",
  "first_name": "Persona",
  "last_name": "De Prueba",
  "idcard_file2": null,
  "is_intercoop": false,
  "intercoop_external_id": null,
  "intercoop": null,
  "favorites": []
}
"""

/** **Synthetic**: [PERSON_PROFILE_JSON] after the member was deactivated (`consumer/` sends only `is_active`). */
val PERSON_PROFILE_INACTIVE_JSON = PERSON_PROFILE_JSON.replace("\"is_active\": true,", "\"is_active\": false,")

/** GET provider/ (HTTP 200): the entity's record, trimmed (texts shortened, the `*_eu` copies and balance fields kept as sent). */
val ENTITY_PROFILE_JSON = """
{
  "id": "f87a00fe-2147-4e18-b3e1-ef8b6d31f4b3",
  "profile_image": "profiles/example.jpg",
  "social_profiles": [],
  "gallery": {"title": null, "photos": []},
  "offers": [],
  "benefit": null,
  "balance_url": null,
  "is_active": true,
  "cif": "F00000000",
  "email": "entidad@example.org",
  "phone_number": null,
  "member_id": null,
  "address": "",
  "city": null,
  "last_updated": null,
  "registration_date": "2025-06-07",
  "name": "Entidad de Prueba",
  "name_es": "Entidad de Prueba",
  "name_eu": null,
  "description": "<p>Descripci&oacute;n de prueba.</p>",
  "short_description": "Descripción corta de prueba",
  "services": "<p>Servicios de prueba.</p>",
  "latitude": 0.0,
  "longitude": 0.0,
  "legal_form": null,
  "balance_detail": null,
  "webpage_link": null,
  "polymorphic_ctype": 10,
  "node": 1,
  "owner": 22,
  "categories": ["5bee0405-2d34-4975-8c1b-45e2752fee0f"]
}
"""

/**
 * **Synthetic**: the legacy app's `shared_user_data` for a person, as its Gson wrote the `Data` class (`api_key`,
 * `person` with the `Account` / `Person` field names and `@SerializedName`s, `username`; nulls omitted). Built from
 * the legacy model, not captured from a device.
 */
const val LEGACY_USER_DATA_PERSON_JSON = """{"api_key":"LEGACY_API_KEY","person":{"nif":"00000000T","name":"Persona","email":"persona@example.org","surname":"De Prueba","profile_thumbnail":"","address":"Calle Ejemplo 1","fav_entities":["72cd9665-b000-4630-a07e-f2a4fba2cf3f"],"city":"Ciudad","is_guest_account":true,"expiration_date":"2027-01-31","id":"191ed021-38dc-45f9-ad68-cdaa0cd93fdd","is_active":true,"inactive":false,"member_id":"1234","is_intercoop":false,"profile_image":"profiles/persona.jpg"},"username":"persona@example.org"}"""

/** **Synthetic**: the legacy `shared_user_data` for an entity (its many display fields shortened to a few). */
const val LEGACY_USER_DATA_ENTITY_JSON = """{"api_key":"LEGACY_API_KEY","entity":{"name":"Entidad de Prueba","email":"entidad@example.org","cif":"F00000000","short_description":"Descripción corta","categories":["5bee0405-2d34-4975-8c1b-45e2752fee0f"],"latitude":0.0,"longitude":0.0,"id":"f87a00fe-2147-4e18-b3e1-ef8b6d31f4b3","is_active":true,"inactive":false,"profile_image":"profiles/example.jpg"},"username":"entidad@example.org"}"""
