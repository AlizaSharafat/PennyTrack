package com.pennytrack.app.data;

import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class DataChangeNotifier {

    public interface Listener {
        void onDataChanged();
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private DataChangeNotifier() {
    }

    public static void register(Listener listener) {
        if (!LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static void unregister(Listener listener) {
        LISTENERS.remove(listener);
    }

    public static void notifyChanged() {
        MAIN.post(() -> {
            for (Listener listener : LISTENERS) {
                listener.onDataChanged();
            }
        });
    }
}
