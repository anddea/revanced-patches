// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManagerFuture
import android.accounts.OperationCanceledException
import android.os.Bundle
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

// An intent can't carry it to the setup screen.
internal var waitingAccount: AccountAfterSetup? = null

/** The result of an [add] that starts once setup is [done]. */
internal class AccountAfterSetup(
    private val add: () -> AccountManagerFuture<Bundle>,
    private val onCanceled: (AccountManagerFuture<Bundle>) -> Unit,
) : AccountManagerFuture<Bundle> {
    private val added = CompletableFuture<AccountManagerFuture<Bundle>>()

    fun done() {
        if (!isCancelled) added.complete(add())
    }

    override fun cancel(mayInterruptIfRunning: Boolean): Boolean =
        added.cancel(mayInterruptIfRunning).also { if (it) onCanceled(this) }

    override fun isCancelled() = added.isCancelled

    override fun isDone() = added.isDone && (added.isCancelled || added.join().isDone)

    override fun getResult(): Bundle = orCanceled { added.get().result }

    override fun getResult(timeout: Long, unit: TimeUnit): Bundle = orCanceled { added.get(timeout, unit).getResult(timeout, unit) }

    private fun orCanceled(result: () -> Bundle): Bundle =
        try {
            result()
        } catch (exception: CancellationException) {
            throw OperationCanceledException(exception)
        }
}
