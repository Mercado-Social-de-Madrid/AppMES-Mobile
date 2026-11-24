package net.mercadosocial.moneda.fixtures

/*
 * member_status/ answers. A real member's answer was not fetched (it is personal data): the two success bodies are
 * **synthetic**, built from the legacy `api/model/MemberStatus` field names. The error bodies were probed on the live
 * server on 2026-11-24 without a token and with a made-up member id.
 */

/** **Synthetic**: an active consumer member of Madrid. */
const val MEMBER_STATUS_ACTIVE_JSON =
    """{"city": "mad", "is_active": true, "is_guest_account": false, "is_intercoop": false, "member_type": "consumer"}"""

/** **Synthetic**: an inactive member. */
const val MEMBER_STATUS_INACTIVE_JSON =
    """{"city": "mad", "is_active": false, "is_guest_account": false, "is_intercoop": false, "member_type": "consumer"}"""

/** Probed: an unknown member id or node answers 404 with `text/html`; the page itself was not kept, so this body is representative. */
const val MEMBER_STATUS_NOT_FOUND_HTML = """<!doctype html><html lang="en"><head><title>Not Found</title></head><body><h1>Not Found</h1></body></html>"""
