package net.mercadosocial.moneda.features.membercheck.data

import co.touchlab.kermit.Logger
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.features.membercheck.domain.MemberStatus

/** A member check is a one-shot question to the server, never stored (design D1). */
class MemberCheckRepository(private val remoteDS: MemberCheckRemoteDS) {

    suspend fun check(city: String, memberId: String): ApiResult<MemberStatus> =
        remoteDS.getMemberStatus(city = city, memberId = memberId)
            .onFailure { Logger.w { "member check failed: $it" } }
            .map { MemberStatus(memberId = memberId, isActive = it.isActive) }
}
