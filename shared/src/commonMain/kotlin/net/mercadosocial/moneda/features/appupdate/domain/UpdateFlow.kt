package net.mercadosocial.moneda.features.appupdate.domain

/** How "ACTUALIZAR" updates the app on Android (spec `app-update`, "Android update flow"). */
enum class UpdateFlow { Immediate, Flexible, StorePage }

/** Play's update priority (0–5, set per release) from which the immediate flow is preferred. */
const val HIGH_UPDATE_PRIORITY = 4

/**
 * Immediate for a high-priority release when Play allows it; otherwise flexible when allowed, else immediate; the
 * store page when Play allows neither (the legacy fallback). Pure, so the Android checker's choice is tested on the JVM.
 */
fun chooseUpdateFlow(priority: Int, flexibleAllowed: Boolean, immediateAllowed: Boolean): UpdateFlow = when {
    priority >= HIGH_UPDATE_PRIORITY && immediateAllowed -> UpdateFlow.Immediate
    flexibleAllowed -> UpdateFlow.Flexible
    immediateAllowed -> UpdateFlow.Immediate
    else -> UpdateFlow.StorePage
}
