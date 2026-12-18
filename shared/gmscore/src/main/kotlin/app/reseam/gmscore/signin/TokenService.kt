// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.Account
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.os.Parcel
import app.reseam.runtime.Export

private const val DESCRIPTOR = "com.google.android.auth.IAuthManagerService"
private const val GET_TOKEN = IBinder.FIRST_CALL_TRANSACTION
private const val CLEAR_TOKEN = IBinder.FIRST_CALL_TRANSACTION + 1
private const val GET_TOKEN_WITH_ACCOUNT = IBinder.FIRST_CALL_TRANSACTION + 4
private const val GET_ACCOUNTS = IBinder.FIRST_CALL_TRANSACTION + 5

/** Stands in for Play services' token service, which the app's GoogleAuthUtil binds to. */
@Export
class TokenService : Service() {
    override fun onBind(intent: Intent): IBinder = AuthManagerBinder(GoogleAccounts(this))
}

private val HANDLERS = mapOf<Int, GoogleAccounts.(Parcel) -> Bundle>(
    GET_TOKEN to { tokenResult(Account(it.readString()!!, activeAccountType()), it.readString()!!) },
    GET_TOKEN_WITH_ACCOUNT to { tokenResult(it.readTypedObject(Account.CREATOR)!!, it.readString()!!) },
    CLEAR_TOKEN to {
        invalidate(it.readString()!!)
        Bundle().apply { putBoolean("booleanResult", true) }
    },
    GET_ACCOUNTS to { accountsResult() },
)

/** Speaks the `IAuthManagerService` wire format of the Play services client the app ships. */
private class AuthManagerBinder(private val accounts: GoogleAccounts) : Binder() {
    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        val handler = HANDLERS[code] ?: return super.onTransact(code, data, reply, flags)
        data.enforceInterface(DESCRIPTOR)
        val result = accounts.handler(data)
        reply!!.writeNoException()
        reply.writeTypedObject(result, 0)
        return true
    }
}
