package app.antigravitypatch;

import android.os.Process;
import android.util.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;
import java.util.concurrent.Executor;

/** 設定の取得後、本体のエンジンに初期化を予約して画面の構築を続ける。 */
public final class RuntimeBoot {
    private RuntimeBoot() {}

    public static Object startAsync(Object runtimeBridge, Object config, Object startBlock, Object continuation) {
        if (runtimeBridge == null || config == null) return original(runtimeBridge, startBlock, continuation);
        try {
            Class<?> bridge = runtimeBridge.getClass();
            Object scheduler = Objects.requireNonNull(
                    instanceField(bridge, ResolvedSymbols.schedulerField()).get(runtimeBridge));
            Executor executor = (Executor) Objects.requireNonNull(
                    instanceField(scheduler.getClass(), ResolvedSymbols.executorField()).get(scheduler));
            Method start = bridge.getMethod(ResolvedSymbols.startMethod(), config.getClass());
            Field currentConfig = instanceField(bridge, ResolvedSymbols.configField());
            Field state = instanceField(bridge, ResolvedSymbols.stateField());
            Object idle = singleton(ResolvedSymbols.idleClass(), ResolvedSymbols.idleField());
            Object unit = singleton(ResolvedSymbols.unitClass(), ResolvedSymbols.unitField());
            if (Modifier.isStatic(start.getModifiers()) || start.getReturnType() != void.class
                    || currentConfig.getType() != config.getClass() || !state.getType().isInstance(idle)) {
                throw new IllegalStateException();
            }

            // 後続の要求や終了処理が追い越さないよう、戻る前に同じキューへ直接投入する。
            executor.execute(() -> {
                Integer priority = boostPriority();
                try {
                    // 本体の起動ブロックと同じ判定をエンジンスレッド上で行う。
                    if (currentConfig.get(runtimeBridge) == null && state.get(runtimeBridge) == idle) {
                        start.invoke(runtimeBridge, config);
                    }
                } catch (Throwable failure) {
                    // 例外のメッセージや引数には個人情報が含まれ得る。
                    Log.e("AntigravityPatch", "ランタイムの初期化に失敗しました。");
                } finally {
                    if (priority != null) setPriority(priority);
                }
            });
            return unit;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return original(runtimeBridge, startBlock, continuation);
        }
    }

    private static Integer boostPriority() {
        try {
            int priority = Process.getThreadPriority(Process.myTid());
            setPriority(Process.THREAD_PRIORITY_URGENT_DISPLAY);
            return priority;
        } catch (RuntimeException ignored) {
            // 元の優先度が分からない場合は変更しない。
            return null;
        }
    }

    private static void setPriority(int priority) {
        try {
            Process.setThreadPriority(priority);
        } catch (RuntimeException ignored) {
            // 優先度を変更できなくてもエンジンの処理は続ける。
        }
    }

    private static Field instanceField(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getField(name);
        if (Modifier.isStatic(field.getModifiers())) throw new NoSuchFieldException(name);
        return field;
    }

    private static Object singleton(String name, String fieldName) throws ReflectiveOperationException {
        Class<?> type = Class.forName(name);
        Field field = type.getField(fieldName);
        if (!Modifier.isStatic(field.getModifiers()) || field.getType() != type) throw new NoSuchFieldException(name);
        return Objects.requireNonNull(field.get(null));
    }

    /** 元の継続と中断を表す戻り値をそのまま保つ。 */
    private static Object original(Object runtimeBridge, Object startBlock, Object continuation) {
        try {
            Method call = runtimeBridge.getClass().getMethod(ResolvedSymbols.runMethod(),
                    Class.forName(ResolvedSymbols.functionClass()), Class.forName(ResolvedSymbols.continuationClass()));
            return call.invoke(runtimeBridge, startBlock, continuation);
        } catch (Throwable failure) {
            throw new RuntimeException("ランタイムの起動処理を呼び出せませんでした。", failure);
        }
    }
}
