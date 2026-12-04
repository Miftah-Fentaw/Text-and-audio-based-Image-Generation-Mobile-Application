package com.project.imagegeneration.presentation.view;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ViewEmptyBinding;
import com.project.imagegeneration.databinding.ViewHeaderBinding;

public final class Ui {

    private Ui() {
    }

    /** Adds the status bar height to the view's own top padding. */
    public static void padTop(View view) {
        int left = view.getPaddingLeft();
        int top = view.getPaddingTop();
        int right = view.getPaddingRight();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left, top + bars.top, right, v.getPaddingBottom());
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

    /** Dark status bar icons on the light background, light ones in dark mode. */
    public static void matchStatusBarToBackground(Activity activity) {
        int nightMode = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightStatusBars(nightMode != Configuration.UI_MODE_NIGHT_YES);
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

    /** Shrinks the container to the space above the keyboard, so the field in use can be scrolled into view. */
    public static void stayAboveKeyboard(View container) {
        ViewCompat.setOnApplyWindowInsetsListener(container, (v, insets) -> {
            v.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            return insets;
        });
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

    /** Title bar of a screen that is opened on top of a tab. */
    public static void setUpHeader(Fragment fragment, ViewHeaderBinding header, @StringRes int title) {
        padTop(header.header);
        header.title.setText(title);
        header.btnBack.setOnClickListener(
                v -> fragment.requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }

    /** Title bar of a tab, which has nothing to go back to. */
    public static void setUpTabHeader(ViewHeaderBinding header, @StringRes int title) {
        padTop(header.header);
        header.title.setText(title);
        header.btnBack.setVisibility(View.GONE);
        header.title.setPadding(header.header.getPaddingLeft() * 2, 0, 0, 0);
    }

    public static void setUpEmpty(ViewEmptyBinding empty, @StringRes int title, @StringRes int message,
                                  @StringRes int action, Runnable onAction) {
        empty.emptyTitle.setText(title);
        empty.emptyMessage.setText(message);
        empty.emptyAction.setText(action);
        empty.emptyAction.setOnClickListener(v -> onAction.run());
    }

    public static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** A short message at the bottom of the screen, above the tabs when there are any. */
    public static Snackbar message(View view, @StringRes int text, int duration) {
        Snackbar message = Snackbar.make(view, text, duration);
        View createButton = view.getRootView().findViewById(R.id.nav_create);
        if (createButton != null && createButton.isShown()) {
            message.setAnchorView(createButton);
        }
        return message;
    }

    /** Scrolls a row of chips sideways to one that may be past its end. */
    public static void scrollIntoView(HorizontalScrollView row, View chip) {
        chip.post(() -> row.scrollTo(chip.getLeft() - (row.getWidth() - chip.getWidth()) / 2, 0));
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

    /** Runs the action when the user confirms the last field, on the screen or on a hardware keyboard. */
    public static void onDone(TextView field, Runnable action) {
        field.setOnEditorActionListener((v, actionId, event) -> {
            boolean enterKey = event != null && event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (actionId == EditorInfo.IME_ACTION_DONE || enterKey) {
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
