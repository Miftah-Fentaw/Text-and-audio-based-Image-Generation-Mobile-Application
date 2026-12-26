package media.mint.app.data.repository;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import media.mint.app.data.api.ApiClient;
import media.mint.app.data.api.Mappers;
import media.mint.app.data.model.ApiDtos;
import media.mint.app.domain.model.AppContent;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.repository.ContentRepository;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * The content from GET /api/content. The last answer is kept in a file with its ETag, so the app
 * shows it at once, works without a connection, and downloads the content again only when it changed.
 */
public class RemoteContentRepository implements ContentRepository {

    private static final String TAG = "Content";
    private static final String FILE = "content.json";
    /** A refresh sooner than this after the last one is skipped, unless forced */
    private static final long FRESH_MILLIS = 60_000;

    private final File file;
    private final Gson gson = new Gson();
    private final Executor disk = Executors.newSingleThreadExecutor();
    private final MutableLiveData<AppContent> content = new MutableLiveData<>(AppContent.empty());
    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.READY);
    @Nullable
    private String etag;
    private long refreshedAt;
    /** The request being waited for, and the server it went to */
    @Nullable
    private Call<ApiDtos.Content> pending;
    private String askedAddress;

    public RemoteContentRepository(Context context) {
        file = new File(context.getApplicationContext().getFilesDir(), FILE);
        ApiDtos.ContentCache cached = read();
        if (cached != null && cached.content != null) {
            etag = cached.etag;
            publish(Mappers.toContent(cached.content));
        }
    }

    @Override
    public AppContent getContent() {
        AppContent now = content.getValue();
        return now != null ? now : AppContent.empty();
    }

    @Override
    public LiveData<AppContent> observe() {
        return content;
    }

    @Override
    public LiveData<Status> getStatus() {
        return status;
    }

    @Override
    public void refresh() {
        String address = ApiClient.address();
        boolean sameServer = address.equals(askedAddress);
        boolean fresh = !getContent().isEmpty() && refreshedAt > 0
                && SystemClock.elapsedRealtime() - refreshedAt < FRESH_MILLIS;
        if (sameServer && (pending != null || fresh)) {
            return;
        }
        if (pending != null) {
            // The server has moved: the old address may never answer
            Call<ApiDtos.Content> old = pending;
            pending = null;
            old.cancel();
        }
        askedAddress = address;
        status.setValue(Status.LOADING);
        // Without content on the phone there's nothing to compare, so the whole answer is wanted
        String ifNoneMatch = getContent().isEmpty() ? null : etag;
        pending = ApiClient.service().getContent(ifNoneMatch);
        pending.enqueue(new Callback<ApiDtos.Content>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.Content> call, @NonNull Response<ApiDtos.Content> response) {
                if (call != pending) {
                    return;
                }
                pending = null;
                if (response.code() == 304) {
                    refreshedAt = SystemClock.elapsedRealtime();
                    status.setValue(Status.READY);
                    return;
                }
                ApiDtos.Content body = response.body();
                if (!response.isSuccessful() || body == null) {
                    Log.w(TAG, "The server answered " + response.code());
                    status.setValue(Status.FAILED);
                    return;
                }
                etag = response.headers().get("ETag");
                refreshedAt = SystemClock.elapsedRealtime();
                publish(Mappers.toContent(body));
                status.setValue(Status.READY);
                ApiDtos.ContentCache cache = new ApiDtos.ContentCache(etag, body);
                disk.execute(() -> write(cache));
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.Content> call, @NonNull Throwable error) {
                if (call != pending) {
                    return;
                }
                pending = null;
                Log.w(TAG, "Couldn't load the content: " + error);
                status.setValue(Status.FAILED);
            }
        });
    }

    private void publish(AppContent value) {
        ImageStyle.offer(value.getStyles());
        content.setValue(value);
    }

    @Nullable
    private ApiDtos.ContentCache read() {
        if (!file.isFile()) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, ApiDtos.ContentCache.class);
        } catch (IOException | JsonParseException e) {
            Log.w(TAG, "The saved content couldn't be read", e);
            return null;
        }
    }

    private void write(ApiDtos.ContentCache cache) {
        File temporary = new File(file.getPath() + ".tmp");
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(temporary), StandardCharsets.UTF_8)) {
            gson.toJson(cache, writer);
        } catch (IOException e) {
            Log.w(TAG, "The content couldn't be saved", e);
            return;
        }
        if (!temporary.renameTo(file)) {
            Log.w(TAG, "The content couldn't be saved");
        }
    }
}
