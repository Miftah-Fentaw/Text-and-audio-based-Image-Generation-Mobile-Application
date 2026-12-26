package media.mint.app.presentation.view;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import media.mint.app.R;
import media.mint.app.data.api.Connectivity;
import media.mint.app.databinding.ViewEmptyBinding;
import media.mint.app.databinding.ViewHeaderBinding;
import media.mint.app.domain.repository.ContentRepository;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.presentation.widget.PullRefreshLayout;
import media.mint.app.util.Constants;
import media.mint.app.util.ServiceLocator;

import java.util.Calendar;

/** Helpers that many screens share. */
public final class Ui {

    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static boolean isDarkTheme(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Draws behind the system bars, with icons that can be read on the screen background. */
    public static void goEdgeToEdge(Activity activity) {
        goEdgeToEdge(activity, !isDarkTheme(activity));
    }

    /** Draws behind the system bars, with dark bar icons for a light screen and light ones for a dark screen. */
    public static void goEdgeToEdge(Activity activity, boolean darkIcons) {
        goEdgeToEdge(activity.getWindow(), darkIcons);
    }

    /** The same for the window of a full screen dialog. */
    public static void goEdgeToEdge(Window window, boolean darkIcons) {
        WindowCompat.enableEdgeToEdge(window);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(window, window.getDecorView());
        bars.setAppearanceLightStatusBars(darkIcons);
        bars.setAppearanceLightNavigationBars(darkIcons);
    }

    /** True when the user turned animations off in the phone's settings. */
    public static boolean animationsOff(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return !ValueAnimator.areAnimatorsEnabled();
        }
        return Settings.Global.getFloat(context.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
    }

    /** Adds the status bar height to the view's own top padding. */
    public static void padTop(View view) {
        int top = view.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(v.getPaddingLeft(), top + bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        requestInsetsWhenAttached(view);
    }

    /** Adds the status bar to the top and the navigation bar, or the keyboard, to the bottom padding. */
    public static void padSystemBars(View view) {
        int top = view.getPaddingTop();
        int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            v.setPadding(bars.left, top + bars.top, bars.right, bottom + Math.max(bars.bottom, keyboard));
            return insets;
        });
        requestInsetsWhenAttached(view);
    }

    /** Adds the navigation bar height to the view's own bottom padding, unless the keyboard covers that bar. */
    public static void padBottom(View view) {
        int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            int bar = insets.isVisible(WindowInsetsCompat.Type.ime())
                    ? 0 : insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottom + bar);
            return insets;
        });
        requestInsetsWhenAttached(view);
    }

    /** Moves the view below the status bar while its parent stays full height. */
    public static void insetTopMargin(View view) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        int top = params.topMargin;
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            params.topMargin = top + insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()).top;
            v.setLayoutParams(params);
            return insets;
        });
        requestInsetsWhenAttached(view);
    }

    private static void requestInsetsWhenAttached(View view) {
        if (view.isAttachedToWindow()) {
            ViewCompat.requestApplyInsets(view);
            return;
        }
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                v.removeOnAttachStateChangeListener(this);
                ViewCompat.requestApplyInsets(v);
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });
    }

    /** Title bar of a screen that is opened on top of another one. */
    public static void setUpHeader(Fragment fragment, ViewHeaderBinding header, @StringRes int title) {
        padTop(header.header);
        header.title.setText(title);
        header.btnBack.setOnClickListener(
                v -> fragment.requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }

    /** Draws the icon at the start of a text at the given size, instead of the size it was drawn at. */
    public static void shrinkStartIcon(TextView text, int sizeDp) {
        Drawable[] icons = text.getCompoundDrawablesRelative();
        if (icons[0] != null) {
            int size = dp(text.getContext(), sizeDp);
            icons[0].setBounds(0, 0, size, size);
            text.setCompoundDrawablesRelative(icons[0], icons[1], icons[2], icons[3]);
        }
    }

    public static void setUpEmpty(ViewEmptyBinding empty, @StringRes int title, @StringRes int message,
                                  @StringRes int action, Runnable onAction) {
        empty.emptyTitle.setText(title);
        empty.emptyMessage.setText(message);
        empty.emptyAction.setText(action);
        empty.emptyAction.setOnClickListener(v -> onAction.run());
    }

    /**
     * Pull to refresh with the Mint animation. {@code scrolling} is the list inside: only when it is
     * at the top does pulling down refresh, even when it sits in a frame with its empty view. After
     * letting go, {@code loading} shows over the screen while it loads.
     */
    public static void setUpRefresh(PullRefreshLayout refresh, View scrolling, LoadingOverlay loading,
                                    Runnable onRefresh) {
        refresh.setScrollingView(scrolling);
        refresh.setOnRefreshListener(() -> {
            loading.asked();
            onRefresh.run();
        });
    }

    /** The empty view saying a list couldn't load, with Try again. */
    public static void showLoadError(ViewEmptyBinding empty, String error, Runnable retry) {
        setUpEmpty(empty, R.string.list_error_title, R.string.list_error_title, R.string.retry, retry);
        empty.emptyMessage.setText(error);
        empty.emptyIcon.setImageResource(R.drawable.ic_cloud_off);
    }

    /** Runs each time the connection comes back while the owner is there, not for the past. */
    public static void onReconnect(LifecycleOwner owner, Runnable reload) {
        Integer seen = Connectivity.returns().getValue();
        Connectivity.returns().observe(owner, count -> {
            if (!count.equals(seen)) {
                reload.run();
            }
        });
    }

    public static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /**
     * Covers a screen made from the server's content (ideas, styles, tips, prompt words) while that
     * loads for the first time. If it can't load, a message offers to try again.
     */
    public static LoadingOverlay coverWhileContentLoads(Fragment fragment, @StringRes int message) {
        LoadingOverlay loading = LoadingOverlay.attach(fragment);
        ContentRepository content = ServiceLocator.content();
        Snackbar[] told = {null};
        Runnable update = () -> {
            ContentRepository.Status status = content.getStatus().getValue();
            boolean empty = content.getContent().isEmpty();
            loading.setLoading(status == ContentRepository.Status.LOADING, empty, message);
            if (status != ContentRepository.Status.FAILED || !empty) {
                // Trying again, by itself when the connection is back, or loaded
                if (told[0] != null) {
                    told[0].dismiss();
                    told[0] = null;
                }
            } else if (told[0] == null && fragment.getView() != null) {
                told[0] = message(fragment.requireView(), R.string.content_failed, Snackbar.LENGTH_INDEFINITE)
                        .setAction(R.string.retry, v -> content.refresh());
                told[0].show();
            }
        };
        content.getStatus().observe(fragment.getViewLifecycleOwner(), status -> update.run());
        content.observe().observe(fragment.getViewLifecycleOwner(), value -> update.run());
        return loading;
    }

    /** Loads the picture of an idea or a style. Without one, a plain tile stands in. */
    public static void loadPicture(ImageView view, @Nullable String url) {
        if (url == null || url.isEmpty()) {
            Glide.with(view).clear(view);
            view.setImageResource(R.color.image_placeholder);
            return;
        }
        Glide.with(view)
                .load(url)
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .transition(DrawableTransitionOptions.withCrossFade(200))
                .into(view);
    }

    /** Shows or hides with a short fade. */
    public static void fade(View view, boolean visible) {
        if (visible == (view.getVisibility() == View.VISIBLE)) {
            return;
        }
        view.animate().cancel();
        if (visible) {
            view.setAlpha(0f);
            view.setVisibility(View.VISIBLE);
            view.animate().alpha(1f).setDuration(200).start();
        } else {
            view.animate().alpha(0f).setDuration(150).withEndAction(() -> {
                view.setVisibility(View.GONE);
                view.setAlpha(1f);
            }).start();
        }
    }

    /** A short message at the bottom of the screen, above the tabs when there are any. */
    public static Snackbar message(View view, @StringRes int text, int duration) {
        return anchor(Snackbar.make(view, text, duration), view);
    }

    public static Snackbar message(View view, CharSequence text, int duration) {
        return anchor(Snackbar.make(view, text, duration), view);
    }

    private static Snackbar anchor(Snackbar message, View view) {
        View bar = view.getRootView().findViewById(R.id.bottom_bar);
        if (bar != null && bar.isShown()) {
            message.setAnchorView(bar);
        }
        return message;
    }

    /** A light tap that confirms an action. */
    public static void haptic(View view) {
        view.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }

    /** A line above a form: a problem in red, or news in the accent colour. Null hides it. */
    public static void showMessage(TextView view, @Nullable CharSequence text, boolean problem) {
        if (text == null) {
            fade(view, false);
            return;
        }
        view.setBackgroundResource(problem ? R.drawable.bg_message_error : R.drawable.bg_message_info);
        view.setText(text);
        fade(view, true);
    }

    @StringRes
    public static int greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 5 && hour < 12 ? R.string.greeting_morning
                : hour >= 12 && hour < 18 ? R.string.greeting_afternoon : R.string.greeting_evening;
    }

    /** Scrolls a row of chips sideways to one that may be past its end. */
    public static void scrollIntoView(HorizontalScrollView row, View chip) {
        chip.post(() -> row.smoothScrollTo(chip.getLeft() - (row.getWidth() - chip.getWidth()) / 2, 0));
    }

    /** Puts the cursor in the field and opens the keyboard, once the screen is in place. */
    public static void startTyping(Activity activity, EditText field) {
        field.requestFocus();
        field.post(() -> {
            if (field.isAttachedToWindow()) {
                WindowCompat.getInsetsController(activity.getWindow(), field)
                        .show(WindowInsetsCompat.Type.ime());
            }
        });
    }

    public static void hideKeyboard(Activity activity, View view) {
        WindowCompat.getInsetsController(activity.getWindow(), view).hide(WindowInsetsCompat.Type.ime());
    }

    /** Runs the action when the user confirms the last field, on the screen or on a hardware keyboard. */
    public static void onDone(TextView field, Runnable action) {
        field.setOnEditorActionListener((v, actionId, event) -> {
            boolean enterKey = event != null && event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_GO || enterKey) {
                action.run();
                return enterKey;
            }
            return false;
        });
    }

    /** Shows the message under the field when the input is not valid. Returns whether it is. */
    public static boolean check(TextInputLayout field, boolean valid, @StringRes int message) {
        field.setError(valid ? null : field.getContext().getString(message));
        return valid;
    }
}
