package com.project.imagegeneration.presentation.view.intro;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ActivityIntroBinding;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.util.ServiceLocator;

/** Explains what the app does: before signing up, and again whenever the user asks how it works. */
public class IntroActivity extends AppCompatActivity {

    private static final String EXTRA_FIRST_RUN = "first_run";

    enum Page {
        TYPE(R.drawable.intro_type, R.string.intro_type_title, R.string.intro_type_message, R.drawable.dots_1),
        SAY(R.drawable.intro_say, R.string.intro_say_title, R.string.intro_say_message, R.drawable.dots_2),
        SEE(R.drawable.intro_see, R.string.intro_see_title, R.string.intro_see_message, R.drawable.dots_3);

        @DrawableRes
        final int picture;
        @StringRes
        final int title;
        @StringRes
        final int message;
        @DrawableRes
        final int dots;

        Page(@DrawableRes int picture, @StringRes int title, @StringRes int message, @DrawableRes int dots) {
            this.picture = picture;
            this.title = title;
            this.message = message;
            this.dots = dots;
        }
    }

    private final Page[] pages = Page.values();
    private boolean firstRun;
    private ActivityIntroBinding binding;

    /** Continues to sign up at the end. */
    public static void openFirstRun(Context context) {
        context.startActivity(new Intent(context, IntroActivity.class).putExtra(EXTRA_FIRST_RUN, true));
    }

    /** Returns to the current screen at the end. */
    public static void open(Context context) {
        context.startActivity(new Intent(context, IntroActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firstRun = getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.matchStatusBarToBackground(this);
        Ui.insetTopMargin(binding.dots);
        Ui.padBottom(binding.buttons);

        binding.pager.setAdapter(new IntroPageAdapter(pages));
        binding.pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                showPosition(position);
            }
        });
        binding.btnSkip.setText(firstRun ? R.string.skip : R.string.close);
        binding.btnSkip.setOnClickListener(v -> leave());
        binding.btnNext.setOnClickListener(v -> {
            int next = binding.pager.getCurrentItem() + 1;
            if (next < pages.length) {
                binding.pager.setCurrentItem(next);
            } else {
                leave();
            }
        });
    }

    private void showPosition(int position) {
        boolean last = position == pages.length - 1;
        binding.dots.setImageResource(pages[position].dots);
        binding.dots.setContentDescription(getString(R.string.page_position, position + 1, pages.length));
        binding.btnNext.setText(!last ? R.string.next : firstRun ? R.string.create_account : R.string.got_it);
        // Keeps its space, so the other button stays in place
        binding.btnSkip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
    }

    private void leave() {
        if (firstRun) {
            ServiceLocator.preferences().setOnboardingComplete();
            startActivity(AuthActivity.signUpIntent(this));
            // Also closes the welcome screen underneath
            finishAffinity();
        } else {
            finish();
        }
    }
}
