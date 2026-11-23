package net.mercadosocial.moneda.testutil

import net.mercadosocial.moneda.util.MailAppLauncher

/** Counts the requests; [opens] decides whether a mail app "was found". */
class FakeMailAppLauncher(var opens: Boolean = true) : MailAppLauncher {
    var requests = 0
        private set

    override fun open(): Boolean {
        requests++
        return opens
    }
}
