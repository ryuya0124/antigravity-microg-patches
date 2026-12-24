package app.antigravitypatch;

import android.accounts.AccountManager;
import android.content.Context;
import android.content.pm.PackageManager;
import java.util.Collections;
import java.util.List;

/** Use Android's visibility rules. Never invent an account ID or an authenticated session. */
public final class Accounts {
    private static volatile Context application;

    public static void initialize(Context context) {
        application = context.getApplicationContext();
    }

    // null leaves the original account reader in control.
    public static List<?> signedOut() {
        Context context = application;
        if (context == null) return null;
        try {
            if (!context.getPackageManager().getApplicationInfo("app.revanced.android.gms", 0).enabled)
                return null;
            if (AccountManager.get(context).getAccountsByType("app.revanced").length == 0)
                return Collections.emptyList();
        } catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
            return null;
        }
        return null;
    }
}
