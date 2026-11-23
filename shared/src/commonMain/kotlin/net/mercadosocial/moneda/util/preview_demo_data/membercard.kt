package net.mercadosocial.moneda.util.preview_demo_data

import net.mercadosocial.moneda.features.membercard.domain.MemberCard
import net.mercadosocial.moneda.features.membercard.domain.MemberType

val demoMemberCard = MemberCard(
    name = "Ana García Rodríguez",
    type = MemberType.Consumer,
    memberId = "000143",
    qrText = "https://example.org/socia/?city=mad&member_id=000143",
    avatarUrl = null,
    isActive = true,
)
