package net.mercadosocial.moneda.util

/** Opens the device's mail app on its inbox (legacy `LoginPresenter.openEmailApp`), after a password reset. */
interface MailAppLauncher {
    /** False when no mail app can be opened; the caller then says so. */
    fun open(): Boolean
}
