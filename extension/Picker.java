package app.antigravitypatch;

import android.accounts.AccountManager;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** 本体の結果処理とリクエスト番号を共有しない、非公開の選択画面。 */
public final class Picker extends Activity {
    private static final int CHOOSE = 1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        // 画面回転後はシステムが選択結果を引き継ぐ。
        if (state != null) return;
        if (!Accounts.available(this)) {
            fail("microG RE をインストールして有効にしてください。", "Install and enable microG RE.");
            return;
        }
        try {
            // 種別を一つに限定すると、対象が 0 件のときは Android が直接追加画面を開く。
            Intent picker = AccountManager.newChooseAccountIntent(null, null,
                    new String[]{Accounts.TYPE}, null, null, null, null);
            startActivityForResult(picker, CHOOSE);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            fail("アカウント選択画面を開けません。", "Could not open the account chooser.");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != CHOOSE) return;
        if (result != RESULT_OK || data == null) {
            Accounts.clearPendingCallback();
            finish();
            return;
        }
        String name = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        if (name != null && !name.isEmpty() && Accounts.TYPE.equals(data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE))) {
            Accounts.initialize(this);
            Accounts.deliverChoice(name, Accounts.TYPE);
            finish();
            return;
        }
        fail("アカウントを確認できません。もう一度選択してください。",
             "Account unavailable. Please select it again.");
    }

    private void fail(String ja, String en) {
        Accounts.clearPendingCallback();
        boolean japanese = "ja".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        Toast.makeText(this, japanese ? ja : en, Toast.LENGTH_LONG).show();
        finish();
    }
}
