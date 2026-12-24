package app.antigravitypatch;

import android.accounts.AccountManager;
import android.accounts.AccountManagerCallback;
import android.accounts.AccountManagerFuture;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** アカウントの選択結果を、元の追加処理が受け取る形式で一度だけ返す。 */
public final class Accounts {
    static final String TYPE = "app.revanced";
    static final String SERVICE = "app.revanced.android.gms";
    private static final AtomicReference<AccountManagerCallback<Bundle>> pending = new AtomicReference<>();
    private static volatile Handler mainHandler;

    private Accounts() {}

    public static void initialize(Context context) {
        mainHandler = new Handler(context.getMainLooper());
    }

    static boolean available(Context context) {
        try {
            return context.getPackageManager().getApplicationInfo(SERVICE, 0).enabled;
        } catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
            return false;
        }
    }

    public static void choose(Activity parent, AccountManagerCallback<Bundle> callback) {
        if (parent == null || parent.isFinishing() || parent.isDestroyed()) return;
        if (mainHandler == null) initialize(parent);
        pending.set(callback);
        try {
            parent.startActivity(new Intent(parent, Picker.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            pending.compareAndSet(callback, null);
        }
    }

    static void clearPendingCallback() {
        pending.set(null);
    }

    static void deliverChoice(String accountName, String accountType) {
        AccountManagerCallback<Bundle> callback = pending.getAndSet(null);
        if (callback == null) return;
        Bundle result = new Bundle();
        result.putString(AccountManager.KEY_ACCOUNT_NAME, accountName);
        result.putString(AccountManager.KEY_ACCOUNT_TYPE, accountType);
        mainHandler.post(() -> callback.run(new CompletedChoice(result)));
    }

    private static final class CompletedChoice implements AccountManagerFuture<Bundle> {
        private final Bundle result;

        CompletedChoice(Bundle result) {
            this.result = result;
        }

        @Override public boolean cancel(boolean mayInterruptIfRunning) { return false; }
        @Override public boolean isCancelled() { return false; }
        @Override public boolean isDone() { return true; }
        @Override public Bundle getResult() { return result; }
        @Override public Bundle getResult(long timeout, TimeUnit unit) { return result; }
    }
}
