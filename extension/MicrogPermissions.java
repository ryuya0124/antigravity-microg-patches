package app.antigravitypatch;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.FragmentManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.os.Bundle;
import android.os.Handler;
import java.util.ArrayList;

/** 有効な microG RE が権限を提供している場合に限り、初回の選択を促す。 */
public final class MicrogPermissions {
    private static final String EXTENDED = "app.revanced.gms.EXTENDED_ACCESS";
    private static final String PREFS = "morphe_microg_permissions";
    private static final String DECIDED = "explanation_decided_v1";
    private static final String TAG = "morphe.microg.account.permissions";
    private static final int REQUEST = 0x6d47;

    private MicrogPermissions() {}

    private static SharedPreferences preferences(Activity activity) {
        return activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String[] missingPermissions(Activity activity) {
        if (!Accounts.available(activity)) return new String[0];
        try {
            PermissionInfo permission = activity.getPackageManager().getPermissionInfo(EXTENDED, 0);
            if (!Accounts.SERVICE.equals(permission.packageName)
                    || permission.getProtection() != PermissionInfo.PROTECTION_DANGEROUS) return new String[0];
        } catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
            return new String[0];
        }
        ArrayList<String> missing = new ArrayList<>();
        for (String permission : new String[]{Manifest.permission.GET_ACCOUNTS, EXTENDED}) {
            if (activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        return missing.toArray(new String[0]);
    }

    private static boolean needsExplanation(Activity activity) {
        return activity != null && !activity.isFinishing() && !activity.isDestroyed()
                && !preferences(activity).getBoolean(DECIDED, false)
                && missingPermissions(activity).length != 0;
    }

    public static void onCreate(Activity activity) {
        // 本体の super.onCreate とフラグメントの復元が済んでから表示する。
        new Handler(activity.getMainLooper()).post(() -> {
            if (!needsExplanation(activity)) return;
            FragmentManager manager = activity.getFragmentManager();
            if (!manager.isDestroyed() && !manager.isStateSaved() && manager.findFragmentByTag(TAG) == null) {
                new PermissionDialog().show(manager, TAG);
            }
        });
    }

    /** 標準のフラグメントに回転時のダイアログ復元を任せる。 */
    public static final class PermissionDialog extends DialogFragment implements DialogInterface.OnClickListener {
        @Override public void onStart() {
            super.onStart();
            if (!needsExplanation(getActivity())) dismissAllowingStateLoss();
        }

        @Override public Dialog onCreateDialog(Bundle state) {
            Activity activity = getActivity();
            boolean japanese = "ja".equals(activity.getResources().getConfiguration().getLocales().get(0).getLanguage());
            return new AlertDialog.Builder(activity)
                    .setTitle(japanese ? "Antigravity のアカウントへのアクセス" : "Account access for Antigravity")
                    .setMessage(japanese
                            ? "microG RE で Google アカウントを使うために、次の画面で権限を確認します。Android では「連絡先」や「不明な操作」と表示される場合があります。後からアプリ情報で権限を変更できます。"
                            : "Antigravity needs permission to access your Google account through microG RE. Android may label these permissions Contacts or an unknown action. You can change them later in App info.")
                    .setPositiveButton(japanese ? "続行" : "Continue", this)
                    .setNegativeButton(japanese ? "後で" : "Not now", this)
                    .create();
        }

        private void rememberDecision() {
            Activity activity = getActivity();
            if (activity != null) preferences(activity).edit().putBoolean(DECIDED, true).apply();
        }

        @Override public void onClick(DialogInterface dialog, int which) {
            rememberDecision();
            Activity activity = getActivity();
            if (which == DialogInterface.BUTTON_POSITIVE && activity != null
                    && !activity.isFinishing() && !activity.isDestroyed()) {
                String[] missing = missingPermissions(activity);
                if (missing.length != 0) activity.requestPermissions(missing, REQUEST);
            }
        }

        @Override public void onCancel(DialogInterface dialog) {
            rememberDecision();
            super.onCancel(dialog);
        }
    }
}
