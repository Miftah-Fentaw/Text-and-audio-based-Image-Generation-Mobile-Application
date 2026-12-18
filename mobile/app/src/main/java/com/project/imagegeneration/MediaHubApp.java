package com.project.imagegeneration;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project.imagegeneration.data.api.DevServer;
import com.project.imagegeneration.presentation.view.Notifications;
import com.project.imagegeneration.util.ServiceLocator;

public class MediaHubApp extends Application {

    private static int startedActivities;

    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.init(this);
        ServiceLocator.preferences().applyTheme();
        Notifications.createChannel(this);
        registerActivityLifecycleCallbacks(new VisibilityTracker());
        if (BuildConfig.DEBUG) {
            // The computer running the server may have another address on this network
            DevServer.find(ServiceLocator.preferences(), null);
        }
    }

    /** Whether one of the app's screens is on screen, so a finished image can be shown instead of notified. */
    public static boolean isInForeground() {
        return startedActivities > 0;
    }

    private static class VisibilityTracker implements ActivityLifecycleCallbacks {
        @Override
        public void onActivityStarted(@NonNull Activity activity) {
            startedActivities++;
        }

        @Override
        public void onActivityStopped(@NonNull Activity activity) {
            startedActivities--;
        }

        @Override
        public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
        }

        @Override
        public void onActivityResumed(@NonNull Activity activity) {
        }

        @Override
        public void onActivityPaused(@NonNull Activity activity) {
        }

        @Override
        public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
        }

        @Override
        public void onActivityDestroyed(@NonNull Activity activity) {
        }
    }
}
