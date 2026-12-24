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
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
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
    private static final String STATUS = "com.google.android.gms.common.api.Status";
    private static final Map<String, String> accountIds = new ConcurrentHashMap<>();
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
            Class<?> taskClass = Class.forName("qyp");
            Object task = taskClass.getConstructor().newInstance();
            Method success = taskClass.getMethod("s", Object.class);
            Method failure = taskClass.getMethod("r", Exception.class);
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
        Class<?> statusClass = Class.forName(STATUS);
        Object status = statusClass.getConstructor(int.class, String.class, PendingIntent.class, Class.forName("qev"))
                .newInstance(code, message, recovery, null);
        // 本体の jyw.c は qbu を受け取ると復旧用 PendingIntent を直ちに参照する。
        return (Exception) Class.forName(recovery != null ? "qbu" : "qbi")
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
            boolean includeRestricted = (boolean) field(request, "d");
            String type = (String) field(request, "a");
            List<Object> accounts = new ArrayList<>();
            if ((Accounts.TYPE.equals(type) || "com.google".equals(type)) && Accounts.available(context)) {
                Constructor<?> googleAccount = Class.forName("qbq")
                        .getConstructor(String.class, String.class, String.class);
                for (Account account : visibleAccounts(context)) {
                    String id = accountId(context, account);
                    if (id != null) accounts.add(googleAccount.newInstance(id, Accounts.TYPE, account.name));
                }
            }
            return Class.forName("qbm").getConstructor(List.class, List.class)
                    .newInstance(accounts, includeRestricted ? Collections.emptyList() : null);
        });
    }

    private static Collection<Account> visibleAccounts(Context context) {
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
        return accounts.values();
    }

    private static String accountId(Context context, Account account) {
        String id = accountIds.get(account.name);
        if (id != null) return id;
        try {
            Bundle result = transact(context, GET_TOKEN_WITH_ACCOUNT, account, ACCOUNT_ID_SCOPE, callerExtras(context));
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
        if (id == null || id.isEmpty()) return null;
        accountIds.put(account.name, id);
        return id;
    }

    private static Account resolveAccount(Context context, Object request) throws ReflectiveOperationException {
        Object account = field(request, "a");
        if (account != null) {
            String name = (String) field(account, "c");
            return name == null || name.isEmpty() ? null : new Account(name, Accounts.TYPE);
        }
        String id = (String) field(request, "b");
        if (id != null && !id.isEmpty() && Accounts.available(context)) {
            for (Account candidate : visibleAccounts(context)) {
                if (id.equals(accountId(context, candidate))) return candidate;
            }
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
        List<String> oauth = (List<String>) field(request, "c");
        if (oauth != null && !oauth.isEmpty()) return formatScope("oauth2:", oauth);
        List<String> tokenIds = (List<String>) field(request, "f");
        if (tokenIds != null && !tokenIds.isEmpty()) {
            return formatScope("audience:server:client_id:", tokenIds.subList(0, 1));
        }
        List<String> urls = (List<String>) field(request, "d");
        if (urls != null && !urls.isEmpty()) return formatScope("weblogin:", urls);
        List<String> client = (List<String>) field(request, "e");
        return client == null ? "" : formatScope("", client);
    }

    public static Object getToken(Context context, Object request) {
        return async(() -> {
            String scope = scope(request);
            if (scope.isEmpty()) throw authError(49502, "Invalid scope", null);
            Account account = resolveAccount(context, request);
            if (account == null) throw authError(49509, "Account not found", null);

            Bundle extras = callerExtras(context);
            extras.putBoolean("handle_notification", (boolean) field(request, "i"));
            int delegationType = (int) field(request, "g");
            if (delegationType != 0) {
                extras.putInt("delegation_type", delegationType);
                extras.putString("delegatee_user_id", (String) field(request, "h"));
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
                    expiration = (Long) field(data, "c");
                    scopes = (List<?>) field(data, "f");
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // 付加情報を復元できない場合も、取得済みのトークンは利用できる。
        }
        Class<?> metadata = Class.forName("qbt");
        Object details = metadata.getConstructor(Long.class, List.class).newInstance(expiration, scopes);
        return Class.forName("qbp").getConstructor(String.class, metadata).newInstance(token, details);
    }

    private static Bundle callerExtras(Context context) {
        Bundle extras = new Bundle();
        extras.putString("androidPackageName", context.getPackageName());
        extras.putInt("callerUid", Process.myUid());
        extras.putInt("callerPid", Process.myPid());
        return extras;
    }

    /** 接続から切断までを一回の要求に閉じ、待機と通信はワーカースレッドだけで行う。 */
    private static Bundle transact(Context context, int code, Account account, String value, Bundle extras)
            throws IOException {
        AuthConnection connection = new AuthConnection();
        try {
            if (!context.bindService(new Intent().setComponent(AUTH_SERVICE), connection, Context.BIND_AUTO_CREATE)) {
                throw new IOException("Auth service unavailable");
            }
            IBinder service = connection.awaitService();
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
                if (!service.transact(code, data, reply, 0)) throw new IOException("Auth transaction unavailable");
                reply.readException();
                if (code == CLEAR_TOKEN || reply.readInt() == 0) return null;
                Bundle result = Bundle.CREATOR.createFromParcel(reply);
                result.setClassLoader(context.getClassLoader());
                return result;
            } finally {
                reply.recycle();
                data.recycle();
            }
        } catch (RemoteException unavailable) {
            throw new IOException("Auth service disconnected");
        } finally {
            try {
                context.unbindService(connection);
            } catch (IllegalArgumentException ignored) {
                // 接続要求が拒否され、登録自体が行われなかった場合。
            }
        }
    }

    private static final class AuthConnection implements ServiceConnection {
        private final CountDownLatch ready = new CountDownLatch(1);
        private volatile IBinder service;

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

        IBinder awaitService() throws IOException {
            try {
                if (!ready.await(10, TimeUnit.SECONDS)) throw new IOException("Auth service timeout");
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IOException("Auth connection interrupted");
            }
            IBinder binder = service;
            if (binder == null) throw new IOException("Auth service unavailable");
            return binder;
        }
    }
}
