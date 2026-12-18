package com.project.imagegeneration.data.api;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.data.local.AppPreferences;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Debug builds: finds the computer that runs the server, so a phone needs no address set up. The
 * build lists the addresses the computer had on its networks (DEV_SERVERS). When the address in
 * use doesn't answer, the first of those that answers as the server becomes the server address.
 */
public final class DevServer {

    private static final int WAIT_SECONDS = 4;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    private DevServer() {
    }

    /** Looks in the background, then runs {@code then}, if any, on the main thread. */
    public static void find(AppPreferences preferences, @Nullable Runnable then) {
        executor.execute(() -> {
            findBlocking(preferences);
            if (then != null) {
                new Handler(Looper.getMainLooper()).post(then);
            }
        });
    }

    @WorkerThread
    private static void findBlocking(AppPreferences preferences) {
        List<String> candidates = parse(BuildConfig.DEV_SERVERS);
        if (!BuildConfig.DEBUG || candidates.isEmpty()) {
            return;
        }
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(2, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .callTimeout(WAIT_SECONDS, TimeUnit.SECONDS)
                .build();
        String current = preferences.getServerUrl();
        if (answers(client, current)) {
            return;
        }
        candidates.remove(current);
        String found = firstToAnswer(client, candidates);
        if (found != null) {
            preferences.setServerUrl(found);
        }
    }

    /** "http://a:8000/,http://b:8000/" as a list, without blanks. */
    static List<String> parse(String list) {
        List<String> urls = new ArrayList<>();
        for (String url : list.split(",")) {
            if (!url.trim().isEmpty() && !urls.contains(url.trim())) {
                urls.add(url.trim());
            }
        }
        return urls;
    }

    /** Whether a health check answer comes from this app's server. */
    static boolean isServer(@Nullable String body) {
        if (body == null) {
            return false;
        }
        try {
            JsonElement json = JsonParser.parseString(body);
            JsonElement status = json.isJsonObject() ? json.getAsJsonObject().get("status") : null;
            return status != null && status.isJsonPrimitive() && "online".equals(status.getAsString());
        } catch (JsonParseException | IllegalStateException e) {
            return false;
        }
    }

    private static boolean answers(OkHttpClient client, String url) {
        try (Response response = client.newCall(new Request.Builder().url(url).build()).execute()) {
            ResponseBody body = response.body();
            return response.isSuccessful() && body != null && isServer(body.string());
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Asks them all at once. Null when none answers in time. */
    @Nullable
    private static String firstToAnswer(OkHttpClient client, List<String> urls) {
        if (urls.isEmpty()) {
            return null;
        }
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> found = new AtomicReference<>();
        AtomicInteger left = new AtomicInteger(urls.size());
        for (String url : urls) {
            Request request;
            try {
                request = new Request.Builder().url(url).build();
            } catch (IllegalArgumentException e) {
                if (left.decrementAndGet() == 0) {
                    done.countDown();
                }
                continue;
            }
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    if (left.decrementAndGet() == 0) {
                        done.countDown();
                    }
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) {
                    try (ResponseBody body = response.body()) {
                        if (response.isSuccessful() && body != null && isServer(body.string())
                                && found.compareAndSet(null, url)) {
                            done.countDown();
                        }
                    } catch (IOException ignored) {
                        // Not the server, or not in time
                    } finally {
                        if (left.decrementAndGet() == 0) {
                            done.countDown();
                        }
                    }
                }
            });
        }
        try {
            done.await(WAIT_SECONDS + 1, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return found.get();
    }
}
