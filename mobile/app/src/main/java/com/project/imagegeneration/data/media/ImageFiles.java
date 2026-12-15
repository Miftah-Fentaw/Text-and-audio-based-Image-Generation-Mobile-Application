package com.project.imagegeneration.data.media;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.project.imagegeneration.util.Constants;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Gets the original file of a generated image, from Glide's cache when it was shown already. */
public final class ImageFiles {

    public interface FileWork {
        /** Runs in the background. */
        void run(File file) throws IOException;
    }

    public interface Done {
        /** Runs on the main thread. */
        void onDone(boolean success);
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainThread = new Handler(Looper.getMainLooper());

    private ImageFiles() {
    }

    /** Downloads the image if needed and runs the work with its file. */
    public static void withFile(Context context, String url, FileWork work, Done done) {
        Glide.with(context.getApplicationContext()).asFile().load(url).timeout(Constants.IMAGE_TIMEOUT_MS)
                .into(new CustomTarget<File>() {
                    @Override
                    public void onResourceReady(@NonNull File file, @Nullable Transition<? super File> transition) {
                        executor.execute(() -> {
                            boolean success;
                            try {
                                work.run(file);
                                success = true;
                            } catch (IOException | RuntimeException e) {
                                success = false;
                            }
                            boolean result = success;
                            mainThread.post(() -> done.onDone(result));
                        });
                    }

                    @Override
                    public void onLoadFailed(@Nullable Drawable errorDrawable) {
                        done.onDone(false);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    /** Copies the image to the phone's photos. */
    public static void saveToPhotos(Context context, String url, Done done) {
        Context app = context.getApplicationContext();
        withFile(app, url, file -> ImageExporter.saveToGallery(app, file), done);
    }
}
