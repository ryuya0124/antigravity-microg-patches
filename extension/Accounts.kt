@file:JvmName("Accounts")

package app.antigravitypatch

import android.accounts.AccountManager
import android.accounts.AccountManagerCallback
import android.accounts.AccountManagerFuture
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal const val TYPE = "app.revanced"
internal const val SERVICE = "app.revanced.android.gms"

private val pending = AtomicReference<AccountManagerCallback<Bundle>?>()
@Volatile private var mainHandler: Handler? = null

fun initialize(context: Context) {
    mainHandler = Handler(context.mainLooper)
}

internal fun available(context: Context): Boolean {
    return try {
        context.packageManager.getApplicationInfo(SERVICE, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

fun choose(parent: Activity?, callback: AccountManagerCallback<Bundle>?) {
    if (parent == null || parent.isFinishing || parent.isDestroyed) return
    if (mainHandler == null) initialize(parent)
    pending.set(callback)
    try {
        parent.startActivity(Intent(parent, Picker::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
    } catch (_: ActivityNotFoundException) {
        pending.compareAndSet(callback, null)
    } catch (_: SecurityException) {
        pending.compareAndSet(callback, null)
    }
}

internal fun clearPendingCallback() {
    pending.set(null)
}

/** アカウントの選択結果を、元の追加処理が受け取る形式で一度だけ返す。 */
internal fun deliverChoice(accountName: String, accountType: String) {
    val callback = pending.getAndSet(null) ?: return
    val result = Bundle()
    result.putString(AccountManager.KEY_ACCOUNT_NAME, accountName)
    result.putString(AccountManager.KEY_ACCOUNT_TYPE, accountType)
    mainHandler?.post(Runnable { callback.run(`Accounts$CompletedChoice`(result)) })
}

private class `Accounts$CompletedChoice`(private val result: Bundle) : AccountManagerFuture<Bundle> {
    override fun cancel(mayInterruptIfRunning: Boolean) = false
    override fun isCancelled() = false
    override fun isDone() = true
    override fun getResult() = result
    override fun getResult(timeout: Long, unit: TimeUnit?) = result
}
