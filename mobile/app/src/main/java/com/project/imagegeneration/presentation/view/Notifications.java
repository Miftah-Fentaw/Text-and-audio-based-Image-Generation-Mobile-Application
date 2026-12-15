package com.project.imagegeneration.presentation.view;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.util.Constants;

/** Tells the user about an image that finished while the app was in the background. */
public final class Notifications {

    private static final String CHANNEL = "images";
    private static final int ID = 1;

    private Notifications() {
    }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                    context.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notification_channel_description));
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    /** Whether Android lets the app show notifications. */
    public static boolean areAllowed(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Shows the finished image, with a preview when it can be loaded. */
    public static void showReady(Context context, HistoryItem item) {
        Context app = context.getApplicationContext();
        Glide.with(app).asBitmap().load(item.getImageUrl()).timeout(Constants.IMAGE_TIMEOUT_MS)
                .override(1024).into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap picture, @Nullable Transition<? super Bitmap> transition) {
                        notifyReady(app, item, picture);
                    }

                    @Override
                    public void onLoadFailed(@Nullable Drawable errorDrawable) {
                        notifyReady(app, item, null);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    public static void showFailed(Context context, String reason) {
        Context app = context.getApplicationContext();
        NotificationCompat.Builder builder = base(app, null)
                .setContentTitle(app.getString(R.string.image_not_ready))
                .setContentText(reason)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(reason));
        post(app, builder);
    }

    private static void notifyReady(Context app, HistoryItem item, @Nullable Bitmap picture) {
        NotificationCompat.Builder builder = base(app, item.getId())
                .setContentTitle(app.getString(R.string.image_ready))
                .setContentText(item.getPromptText());
        if (picture != null) {
            builder.setLargeIcon(picture).setStyle(new NotificationCompat.BigPictureStyle()
                    .bigPicture(picture).bigLargeIcon((Bitmap) null).setSummaryText(item.getPromptText()));
        }
        post(app, builder);
    }

    private static NotificationCompat.Builder base(Context app, @Nullable String creationId) {
        Intent open = new Intent(app, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (creationId != null) {
            open.putExtra(MainActivity.EXTRA_CREATION_ID, creationId);
        }
        PendingIntent intent = PendingIntent.getActivity(app, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_sparkle)
                .setColor(ContextCompat.getColor(app, R.color.gradient_start))
                .setContentIntent(intent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
    }

    private static void post(Context app, NotificationCompat.Builder builder) {
        if (areAllowed(app)) {
            try {
                NotificationManagerCompat.from(app).notify(ID, builder.build());
            } catch (SecurityException e) {
                // The permission was taken away in the meantime
            }
        }
    }

    public static void cancel(Context context) {
        NotificationManagerCompat.from(context).cancel(ID);
    }
}
