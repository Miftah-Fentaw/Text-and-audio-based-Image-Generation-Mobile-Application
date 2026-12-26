package media.mint.app.data.api;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Whether the phone has a connection, and when it comes back. A server that answers counts too: with
 * a hotspot on and mobile data off, the phone has no network of its own but reaches the computer.
 */
public final class Connectivity {

    /** Moving from Wi-Fi to mobile data leaves a short gap, which isn't worth telling */
    private static final long OFFLINE_AFTER_MS = 1500;
    /** A network that has just come up often can't look up addresses yet */
    private static final long SETTLE_MS = 800;

    private static final MutableLiveData<Boolean> online = new MutableLiveData<>(true);
    private static final MutableLiveData<Integer> returns = new MutableLiveData<>(0);
    private static final Runnable tellOffline = () -> online.setValue(false);
    private static Handler main;
    private static ConnectivityManager manager;
    private static Runnable onReturn;
    /** The network used last. Main thread only. */
    @Nullable
    private static Network last;
    private static volatile boolean lost;
    private static volatile boolean serverReached;

    private Connectivity() {
    }

    /** @param whenBack run on the main thread when a connection comes back, or another one takes over */
    @MainThread
    public static void start(Context context, Runnable whenBack) {
        main = new Handler(Looper.getMainLooper());
        onReturn = whenBack;
        manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager.getActiveNetwork() == null) {
            lost = true;
            main.postDelayed(tellOffline, OFFLINE_AFTER_MS);
        }
        manager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                main.post(() -> available(network));
            }

            @Override
            public void onLost(@NonNull Network network) {
                main.post(() -> lost(network));
            }
        });
    }

    private static void available(Network network) {
        boolean back = lost || (last != null && !last.equals(network));
        last = network;
        lost = false;
        main.removeCallbacks(tellOffline);
        setOnline();
        if (back) {
            main.removeCallbacks(onReturn);
            main.postDelayed(onReturn, SETTLE_MS);
        }
    }

    private static void lost(Network network) {
        if (last != null && !last.equals(network)) {
            // Another one has already taken over
            return;
        }
        lost = true;
        serverReached = false;
        main.removeCallbacks(onReturn);
        main.removeCallbacks(tellOffline);
        main.postDelayed(tellOffline, OFFLINE_AFTER_MS);
    }

    private static void setOnline() {
        if (!Boolean.TRUE.equals(online.getValue())) {
            online.setValue(true);
        }
    }

    /** False once the phone has been without a connection for a moment. */
    public static LiveData<Boolean> online() {
        return online;
    }

    /** Goes up each time the connection is back and ready, for screens that couldn't load. */
    public static LiveData<Integer> returns() {
        return returns;
    }

    /** Call when everything is ready to load again after a drop. */
    @MainThread
    public static void announceReturn() {
        Integer count = returns.getValue();
        returns.setValue(count != null ? count + 1 : 1);
    }

    /** Any thread. */
    public static boolean hasNoNetwork() {
        return lost && !serverReached;
    }

    /** Connected, as to a Wi-Fi router, but Android found no internet behind it. Any thread. */
    public static boolean hasNoInternet() {
        Network network = manager != null ? manager.getActiveNetwork() : null;
        NetworkCapabilities can = network != null ? manager.getNetworkCapabilities(network) : null;
        return can != null && !can.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    /** Any thread. */
    static void serverAnswered() {
        if (lost && !serverReached) {
            serverReached = true;
            main.post(() -> {
                main.removeCallbacks(tellOffline);
                setOnline();
            });
        }
    }

    /** Any thread. */
    static void serverFailed() {
        if (lost && serverReached) {
            serverReached = false;
            main.post(() -> {
                if (hasNoNetwork()) {
                    tellOffline.run();
                }
            });
        }
    }
}
