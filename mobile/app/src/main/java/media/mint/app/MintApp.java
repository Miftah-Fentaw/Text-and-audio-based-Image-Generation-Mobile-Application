package media.mint.app;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import media.mint.app.data.api.DevServer;
import media.mint.app.presentation.view.Notifications;
import media.mint.app.util.ServiceLocator;

public class MintApp extends Application {

    private static int startedActivities;

    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.init(this);
        ServiceLocator.preferences().applyTheme();
        Notifications.createChannel(this);
        registerActivityLifecycleCallbacks(new VisibilityTracker());
        if (BuildConfig.DEBUG) {
            // The computer running the server may have another address on this network. The
            // content is loaded once it's known.
            DevServer.find(ServiceLocator.preferences(), () -> ServiceLocator.content().refresh());
        } else {
            ServiceLocator.content().refresh();
        }
    }

    /** Whether one of the app's screens is on screen, so a finished image can be shown instead of notified. */
    public static boolean isInForeground() {
        return startedActivities > 0;
    }

    private static class VisibilityTracker implements ActivityLifecycleCallbacks {
        @Override
        public void onActivityStarted(@NonNull Activity activity) {
            if (startedActivities++ == 0) {
                // Back in the app: the ideas, styles and tips may have changed on the server
                ServiceLocator.content().refresh();
            }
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
