package app.antigravitypatch;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Private activity so the host needs no request-code or result-handler changes. */
public final class Picker extends Activity {
    private static final int CHOOSE = 1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        // The framework restores outstanding child results after configuration changes.
        if (state != null) return;
        if (!Accounts.available(this)) {
            done("microG RE をインストールして有効にしてください。", "Install and enable microG RE.");
            return;
        }
        try {
            Intent picker = AccountManager.newChooseAccountIntent(null, null,
                    new String[]{Accounts.TYPE}, null, null, null, null);
            startActivityForResult(picker, CHOOSE);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            done("アカウント選択画面を開けません。", "Could not open the account chooser.");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != CHOOSE) return;
        if (result != RESULT_OK || data == null) {
            finish();
            return;
        }
        String name = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        if (name != null && Accounts.TYPE.equals(data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE))) {
            try {
                for (Account account : AccountManager.get(this).getAccountsByType(Accounts.TYPE)) {
                    if (name.equals(account.name)) {
                        done("アカウントを選択しました。Antigravity は未ログインです。",
                             "Account selected. Antigravity is still signed out.");
                        return;
                    }
                }
            } catch (SecurityException denied) {
                // Do not restart account creation if visibility was denied.
            }
        }
        done("アカウントを確認できません。もう一度選択してください。",
             "Account unavailable. Please select it again.");
    }

    private void done(String ja, String en) {
        boolean japanese = "ja".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        Toast.makeText(this, japanese ? ja : en, Toast.LENGTH_LONG).show();
        finish();
    }
}
