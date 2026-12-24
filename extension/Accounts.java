package app.antigravitypatch;

import android.accounts.AccountManager;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import java.util.Collections;
import java.util.List;

/** The launcher and the account reader must not start a sign-in flow on their own. */
public final class Accounts {
    static final String TYPE = "app.revanced";
    static final String SERVICE = "app.revanced.android.gms";
    private static volatile Context application;

    public static void initialize(Context context) {
        application = context.getApplicationContext();
    }

    static boolean available(Context context) {
        try {
            return context.getPackageManager().getApplicationInfo(SERVICE, 0).enabled;
        } catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
            return false;
        }
    }

    // null delegates to the real account reader. A visible Android account alone
    // does not mean the GoogleAuth account service is available.
    public static List<?> signedOut() {
        Context c = application;
        if (c == null) return null;
        try {
            if (available(c) && AccountManager.get(c).getAccountsByType(TYPE).length > 0) {
                for (String prefix : new String[]{SERVICE, "com.google.android.gms"}) {
                    Intent service = new Intent(prefix + ".auth.aang.events.services.START").setPackage(SERVICE);
                    if (c.getPackageManager().resolveService(service, 0) != null) return null;
                }
            }
        } catch (SecurityException unavailable) {
            // The user can retry manually after changing system settings.
        }
        return Collections.emptyList();
    }

    public static void choose(Activity parent) {
        if (parent != null && !parent.isFinishing() && !parent.isDestroyed()) {
            parent.startActivity(new Intent(parent, Picker.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));
        }
    }
}
