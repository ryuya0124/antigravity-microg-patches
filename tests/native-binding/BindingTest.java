package net.ryuya_dev.agbindcheck;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.*;
import android.os.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Local fork smoke test. No sign-in, no account calls, no application RPCs. */
public final class BindingTest extends Instrumentation {
    private final CountDownLatch ready = new CountDownLatch(1);
    private volatile IBinder service;
    private final ServiceConnection connection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = binder;
            ready.countDown();
        }
        public void onServiceDisconnected(ComponentName name) { service = null; }
        public void onNullBinding(ComponentName name) { ready.countDown(); }
        public void onBindingDied(ComponentName name) { service = null; ready.countDown(); }
    };

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    @Override public void onStart() {
        Context context = getTargetContext();
        Bundle result = new Bundle();
        boolean bound = false, success = false;
        Intent intent = new Intent("com.google.android.gms.auth.aang.events.services.START")
                .setClassName("com.google.android.gms", "org.microg.gms.auth.aang.GoogleAuthAangService");
        try {
            bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
            result.putBoolean("bound", bound);
            if (bound && ready.await(12, TimeUnit.SECONDS)) {
                IBinder binder = service;
                if (binder != null) {
                    boolean alive = binder.isBinderAlive();
                    String descriptor = binder.getInterfaceDescriptor();
                    result.putBoolean("alive", alive);
                    result.putString("descriptor", descriptor);
                    success = alive && "com.google.android.gms.common.internal.IGmsServiceBroker".equals(descriptor);
                }
            }
        } catch (Exception e) {
            result.putString("error", e.getClass().getSimpleName());
        } finally {
            if (bound) {
                context.unbindService(connection);
                result.putBoolean("unbound", true);
            }
        }
        finish(success ? Activity.RESULT_OK : Activity.RESULT_CANCELED, result);
    }
}
