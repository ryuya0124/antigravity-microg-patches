package app.antigravitypatch;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.accounts.AuthenticatorException;
import android.accounts.OperationCanceledException;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** 本体の GoogleAuth タスクを、microG RE の既存の認証サービスで完了させる。 */
public final class AangBridge {
    private static final ComponentName AUTH_SERVICE =
            new ComponentName(Accounts.SERVICE, "com.google.android.gms.auth.GetToken");
    private static final String AUTH_INTERFACE = "com.google.android.auth.IAuthManagerService";
    private static final int CLEAR_TOKEN = 2;
    private static final int GET_TOKEN_WITH_ACCOUNT = 5;
    private static final String ACCOUNT_ID_SCOPE = "^^_account_id_^^";
    private static final Map<String, String> accountIds = new HashMap<>();
    private static final AtomicInteger recoveryRequest = new AtomicInteger();
    private static final ExecutorService workers = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "AntigravityAuth");
        thread.setDaemon(true);
        return thread;
    });

    private AangBridge() {}

    /** タスクを作れない場合だけ null を返し、本体の元の経路に戻す。 */
    private static Object async(Callable<Object> operation) {
        try {
            Class<?> taskClass = Class.forName(ResolvedSymbols.taskClass());
            Object task = taskClass.getConstructor().newInstance();
            Method success = taskClass.getMethod(ResolvedSymbols.taskSuccessMethod(), Object.class);
            Method failure = taskClass.getMethod(ResolvedSymbols.taskFailureMethod(), Exception.class);
            workers.execute(() -> {
                Method complete;
                Object result;
                try {
                    result = operation.call();
                    complete = success;
                } catch (Exception error) {
                    result = error;
                    complete = failure;
                }
                try {
                    complete.invoke(task, result);
                } catch (ReflectiveOperationException ignored) {
                    // 完了通知中に本体のリスナーが失敗しても、同じタスクを再度完了させない。
                }
            });
            return task;
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    private static Object field(Object object, String name) throws ReflectiveOperationException {
        return object.getClass().getField(name).get(object);
    }

    private static Exception authError(int code, String message, PendingIntent recovery)
            throws ReflectiveOperationException {
        Class<?> statusClass = Class.forName(ResolvedSymbols.statusClass());
        Object status = statusClass.getConstructor(int.class, String.class, PendingIntent.class,
                        Class.forName(ResolvedSymbols.statusDetailClass()))
                .newInstance(code, message, recovery, null);
        // 本体は復旧可能な例外を受け取ると PendingIntent を直ちに参照する。
        return (Exception) Class.forName(recovery != null
                ? ResolvedSymbols.recoverableExceptionClass() : ResolvedSymbols.authExceptionClass())
                .getConstructor(statusClass).newInstance(status);
    }

    public static Object fetchAppRestriction(Context context, Object request) {
        return async(() -> {
            throw authError(8, "Account restriction state unavailable", null);
        });
    }

    public static Object hasCapabilities(Context context, Object request) {
        // 権限が限定されたサービスは呼ばず、本体の既定の判定に委ねる。
        return async(() -> Integer.valueOf(-1));
    }

    public static Object clearToken(Context context, String token) {
        return async(() -> {
            if (token != null && !token.isEmpty()) {
                try {
                    transact(context, CLEAR_TOKEN, null, token, callerExtras(context));
                } catch (IOException | RuntimeException ignored) {
                    // サービスが使えなくても Android 側のキャッシュを無効化する。
                }
                try {
                    AccountManager.get(context).invalidateAuthToken(Accounts.TYPE, token);
                } catch (RuntimeException ignored) {
                    // アカウントが削除された場合なども完了扱いにする。
                }
            }
            return null;
        });
    }

    public static Object getAccounts(Context context, Object request) {
        return async(() -> {
            boolean includeRestricted = (boolean) field(request, ResolvedSymbols.includeRestrictedField());
            String type = (String) field(request, ResolvedSymbols.accountTypeField());
            List<Object> accounts = new ArrayList<>();
            if ((Accounts.TYPE.equals(type) || "com.google".equals(type)) && Accounts.available(context)) {
                Constructor<?> googleAccount = Class.forName(ResolvedSymbols.googleAccountClass())
                        .getConstructor(String.class, String.class, String.class);
                for (Map.Entry<Account, String> entry : lookupAccountIds(context, null).entrySet()) {
                    accounts.add(googleAccount.newInstance(entry.getValue(), Accounts.TYPE, entry.getKey().name));
                }
            }
            return Class.forName(ResolvedSymbols.accountsResponseClass()).getConstructor(List.class, List.class)
                    .newInstance(accounts, includeRestricted ? Collections.emptyList() : null);
        });
    }

    private static Map<String, Account> visibleAccounts(Context context) {
        LinkedHashMap<String, Account> accounts = new LinkedHashMap<>();
        // プロバイダーへの問い合わせで Android 側の可視性が変わるため、先に呼ぶ。
        try (ContentProviderClient client = context.getContentResolver()
                .acquireUnstableContentProviderClient(Accounts.SERVICE + ".auth.accounts")) {
            if (client != null) {
                Bundle result = client.call("get_accounts", Accounts.TYPE, null);
                Account[] provided = result == null ? null : result.getParcelableArray("accounts", Account.class);
                if (provided != null) {
                    for (Account account : provided) {
                        if (account != null && Accounts.TYPE.equals(account.type)) accounts.put(account.name, account);
                    }
                }
            }
        } catch (RemoteException | RuntimeException ignored) {
            // 権限がない場合も AccountManager から見える分を取得する。
        }
        try {
            for (Account account : AccountManager.get(context).getAccountsByType(Accounts.TYPE)) {
                accounts.putIfAbsent(account.name, account);
            }
        } catch (RuntimeException ignored) {
            // プロバイダーから取得済みの一覧を保持する。
        }
        return accounts;
    }

    /** 一覧取得と ID 指定の検索を直列化し、重複取得や削除済みの名前の再登録を防ぐ。 */
    private static synchronized Map<Account, String> lookupAccountIds(Context context, String targetId) {
        Map<String, Account> visible = visibleAccounts(context);
        boolean removed = accountIds.keySet().retainAll(visible.keySet());
        SharedPreferences.Editor changes = null;
        boolean changed = false;
        // 全件がメモリに残っていれば再読込は不要。初回は一覧が空でも保存済みの名前を掃除する。
        if (removed || accountIds.isEmpty() || accountIds.size() != visible.size()) {
            try {
                SharedPreferences preferences = context.getSharedPreferences("antigravity_patch_accounts", Context.MODE_PRIVATE);
                changes = preferences.edit();
                for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
                    String name = entry.getKey();
                    Object value = entry.getValue();
                    if (!visible.containsKey(name)) {
                        changes.remove(name);
                        changed = true;
                    } else if (value instanceof String && !((String) value).isEmpty()) {
                        accountIds.putIfAbsent(name, (String) value);
                    }
                }
            } catch (IllegalStateException unavailable) {
                // 端末のロック解除前など、保存領域を利用できない場合も取得は続ける。
            }
        }

        Map<Account, String> result = new LinkedHashMap<>();
        // 最初の未取得分でのみ接続し、同じ一覧の残りの要求にも使う。
        try (AuthConnection connection = new AuthConnection(context)) {
            for (Account account : visible.values()) {
                String id = accountIds.get(account.name);
                if (id == null) {
                    id = requestAccountId(context, connection, account);
                    if (id == null) continue;
                    accountIds.put(account.name, id);
                    if (changes != null) {
                        changes.putString(account.name, id);
                        changed = true;
                    }
                }
                if (targetId != null && !targetId.equals(id)) continue;
                result.put(account, id);
                if (targetId != null) break;
            }
        }
        if (changes != null && changed) changes.apply();
        return result;
    }

    private static String requestAccountId(Context context, AuthConnection connection, Account account) {
        String id = null;
        try {
            Bundle result = connection.transact(GET_TOKEN_WITH_ACCOUNT, account, ACCOUNT_ID_SCOPE, callerExtras(context));
            if (result != null) id = result.getString(AccountManager.KEY_AUTHTOKEN);
        } catch (IOException | RuntimeException ignored) {
            // 直接取得できない場合は Android の認証機能に委ねる。
        }
        if (id == null || id.isEmpty()) {
            try {
                id = AccountManager.get(context).blockingGetAuthToken(account, ACCOUNT_ID_SCOPE, false);
            } catch (AuthenticatorException | OperationCanceledException | IOException | RuntimeException ignored) {
                return null;
            }
        }
        return id == null || id.isEmpty() ? null : id;
    }

    private static Account resolveAccount(Context context, Object request) throws ReflectiveOperationException {
        Object account = field(request, ResolvedSymbols.tokenAccountField());
        if (account != null) {
            String name = (String) field(account, ResolvedSymbols.accountNameField());
            return name == null || name.isEmpty() ? null : new Account(name, Accounts.TYPE);
        }
        String id = (String) field(request, ResolvedSymbols.accountIdField());
        if (id != null && !id.isEmpty() && Accounts.available(context)) {
            return lookupAccountIds(context, id).keySet().stream().findFirst().orElse(null);
        }
        return null;
    }

    private static String formatScope(String prefix, List<String> values) {
        // 空の認可範囲に接頭辞だけを付けて送信しない。
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) return "";
        }
        return prefix + String.join(" ", values);
    }

    @SuppressWarnings("unchecked")
    private static String scope(Object request) throws ReflectiveOperationException {
        List<String> oauth = (List<String>) field(request, ResolvedSymbols.oauthScopesField());
        if (oauth != null && !oauth.isEmpty()) return formatScope("oauth2:", oauth);
        List<String> tokenIds = (List<String>) field(request, ResolvedSymbols.tokenIdsField());
        if (tokenIds != null && !tokenIds.isEmpty()) {
            return formatScope("audience:server:client_id:", tokenIds.subList(0, 1));
        }
        List<String> urls = (List<String>) field(request, ResolvedSymbols.webLoginUrlsField());
        if (urls != null && !urls.isEmpty()) return formatScope("weblogin:", urls);
        List<String> client = (List<String>) field(request, ResolvedSymbols.clientScopesField());
        return client == null ? "" : formatScope("", client);
    }

    public static Object getToken(Context context, Object request) {
        return async(() -> {
            String scope = scope(request);
            if (scope.isEmpty()) throw authError(49502, "Invalid scope", null);
            Account account = resolveAccount(context, request);
            if (account == null) throw authError(49509, "Account not found", null);

            Bundle extras = callerExtras(context);
            extras.putBoolean("handle_notification",
                    (boolean) field(request, ResolvedSymbols.handleNotificationField()));
            int delegationType = (int) field(request, ResolvedSymbols.delegationTypeField());
            if (delegationType != 0) {
                extras.putInt("delegation_type", delegationType);
                extras.putString("delegatee_user_id", (String) field(request, ResolvedSymbols.delegateeIdField()));
            }
            Bundle result;
            try {
                result = transact(context, GET_TOKEN_WITH_ACCOUNT, account, scope, extras);
            } catch (RuntimeException unavailable) {
                throw authError(49508, "Auth service error", null);
            }
            if (result == null) throw authError(49508, "Missing auth response", null);
            String token = result.getString(AccountManager.KEY_AUTHTOKEN);
            if (token != null && !token.isEmpty()) return tokenResponse(context, token, result);

            String error = result.getString("Error");
            PendingIntent recovery = result.getParcelable("userRecoveryPendingIntent", PendingIntent.class);
            if (recovery == null) {
                Intent intent = result.getParcelable("userRecoveryIntent", Intent.class);
                if (intent != null) {
                    recovery = PendingIntent.getActivity(context, recoveryRequest.incrementAndGet(), intent,
                            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);
                }
            }
            if (recovery != null) throw authError(49503, error, recovery);
            if ("NeedPermission".equals(error)) throw authError(49503, error, null);
            if ("NetworkError".equals(error) || "ServiceUnavailable".equals(error)) throw new IOException(error);
            throw authError(49508, error, null);
        });
    }

    private static Object tokenResponse(Context context, String token, Bundle result)
            throws ReflectiveOperationException {
        Long expiration = null;
        List<?> scopes = null;
        try {
            Bundle details = result.getBundle("tokenDetails");
            if (details != null) {
                details.setClassLoader(context.getClassLoader());
                Object data = details.getParcelable("TokenData");
                if (data != null) {
                    expiration = (Long) field(data, ResolvedSymbols.expirationField());
                    scopes = (List<?>) field(data, ResolvedSymbols.grantedScopesField());
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // 付加情報を復元できない場合も、取得済みのトークンは利用できる。
        }
        Class<?> metadata = Class.forName(ResolvedSymbols.tokenMetadataClass());
        Object details = metadata.getConstructor(Long.class, List.class).newInstance(expiration, scopes);
        return Class.forName(ResolvedSymbols.tokenResponseClass()).getConstructor(String.class, metadata)
                .newInstance(token, details);
    }

    private static Bundle callerExtras(Context context) {
        Bundle extras = new Bundle();
        extras.putString("androidPackageName", context.getPackageName());
        extras.putInt("callerUid", Process.myUid());
        extras.putInt("callerPid", Process.myPid());
        return extras;
    }

    /** トークンの取得と無効化は従来どおり要求ごとに接続する。 */
    private static Bundle transact(Context context, int code, Account account, String value, Bundle extras)
            throws IOException {
        try (AuthConnection connection = new AuthConnection(context)) {
            return connection.transact(code, account, value, extras);
        }
    }

    private static final class AuthConnection implements ServiceConnection, AutoCloseable {
        private final Context context;
        private final CountDownLatch ready = new CountDownLatch(1);
        private volatile IBinder service;
        private boolean requested;

        AuthConnection(Context context) {
            this.context = context;
        }

        Bundle transact(int code, Account account, String value, Bundle extras) throws IOException {
            IBinder binder = awaitService();
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(AUTH_INTERFACE);
                if (code == GET_TOKEN_WITH_ACCOUNT) {
                    data.writeInt(1);
                    account.writeToParcel(data, 0);
                }
                data.writeString(value);
                data.writeInt(1);
                extras.writeToParcel(data, 0);
                if (!binder.transact(code, data, reply, 0)) throw new IOException("Auth transaction unavailable");
                reply.readException();
                if (code == CLEAR_TOKEN || reply.readInt() == 0) return null;
                Bundle result = Bundle.CREATOR.createFromParcel(reply);
                result.setClassLoader(context.getClassLoader());
                return result;
            } catch (RemoteException unavailable) {
                throw new IOException("Auth service disconnected");
            } finally {
                reply.recycle();
                data.recycle();
            }
        }

        @Override public void close() {
            if (!requested) return;
            try {
                context.unbindService(this);
            } catch (IllegalArgumentException ignored) {
                // 接続要求が拒否され、登録自体が行われなかった場合。
            }
        }

        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            service = binder;
            ready.countDown();
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            service = null;
            ready.countDown();
        }

        @Override public void onNullBinding(ComponentName name) { onServiceDisconnected(name); }
        @Override public void onBindingDied(ComponentName name) { onServiceDisconnected(name); }

        private IBinder awaitService() throws IOException {
            if (!requested) {
                requested = true;
                if (!context.bindService(new Intent().setComponent(AUTH_SERVICE), this, Context.BIND_AUTO_CREATE)) {
                    throw new IOException("Auth service unavailable");
                }
                try {
                    if (!ready.await(10, TimeUnit.SECONDS)) throw new IOException("Auth service timeout");
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Auth connection interrupted");
                }
            }
            IBinder binder = service;
            if (binder == null) throw new IOException("Auth service unavailable");
            return binder;
        }
    }
}
