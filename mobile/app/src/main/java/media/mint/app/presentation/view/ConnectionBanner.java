package media.mint.app.presentation.view;

import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import media.mint.app.R;
import media.mint.app.data.api.Connectivity;

/** The line above the tabs that says the phone is offline, and for a moment that it's back online. */
final class ConnectionBanner {

    private static final long BACK_SHOWN_MS = 2500;

    private final TextView view;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean offline;

    private ConnectionBanner(TextView view) {
        this.view = view;
    }

    static void attach(TextView view, LifecycleOwner owner) {
        ConnectionBanner banner = new ConnectionBanner(view);
        Connectivity.online().observe(owner, online -> banner.update(Boolean.TRUE.equals(online)));
        owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(LifecycleOwner gone) {
                banner.handler.removeCallbacksAndMessages(null);
            }
        });
    }

    private void update(boolean online) {
        handler.removeCallbacksAndMessages(null);
        if (!online) {
            offline = true;
            say(R.string.offline_banner, R.color.surface_sunken, R.color.text_primary);
        } else if (offline) {
            offline = false;
            say(R.string.online_again, R.color.brand, R.color.on_brand);
            handler.postDelayed(() -> Ui.fade(view, false), BACK_SHOWN_MS);
        }
    }

    private void say(@StringRes int text, @ColorRes int fill, @ColorRes int ink) {
        view.setText(text);
        view.setBackgroundColor(ContextCompat.getColor(view.getContext(), fill));
        view.setTextColor(ContextCompat.getColor(view.getContext(), ink));
        Ui.fade(view, true);
    }
}
