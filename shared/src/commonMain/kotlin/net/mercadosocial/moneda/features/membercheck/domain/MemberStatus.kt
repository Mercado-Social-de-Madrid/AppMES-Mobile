package net.mercadosocial.moneda.features.membercheck.domain

/** The answer to a member check (spec `member-check`, "Member status check"). */
data class MemberStatus(val memberId: String, val isActive: Boolean)
