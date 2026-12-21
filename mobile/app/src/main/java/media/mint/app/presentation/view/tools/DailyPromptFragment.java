package media.mint.app.presentation.view.tools;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import media.mint.app.R;
import media.mint.app.databinding.FragmentDailyBinding;
import media.mint.app.databinding.ItemDailyBinding;
import media.mint.app.domain.model.AppContent;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.Theme;
import media.mint.app.domain.usecase.DailyIdeas;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.create.PromptBuilderFragment;
import media.mint.app.presentation.view.ideas.IdeaFragment;
import media.mint.app.util.ServiceLocator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** A new idea every day, the same for everyone, with the ones from the past week below it. */
public class DailyPromptFragment extends Fragment {

    private static final int EARLIER_DAYS = 6;

    private FragmentDailyBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDailyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.daily_title);
        Ui.coverWhileContentLoads(this, R.string.loading_daily);

        ServiceLocator.content().observe().observe(getViewLifecycleOwner(),
                content -> show(content, savedInstanceState == null));
    }

    /** Today's idea and the ones of the last days, from the ideas the server offers. */
    private void show(AppContent content, boolean animate) {
        Navigator navigator = Navigator.from(this);
        List<Idea> ideas = content.getIdeas();
        Ui.show(binding.content, !ideas.isEmpty());
        if (ideas.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        long today = DailyIdeas.dayNumber(now, TimeZone.getDefault());
        Idea idea = DailyIdeas.forDay(ideas, today);
        boolean first = binding.ideaTitle.getText().length() == 0;

        Ui.loadPicture(binding.picture, idea.getPictureUrl());
        binding.date.setText(dayLabel(now, R.string.daily_today, "EEEEdMMMM"));
        binding.ideaTitle.setText(idea.getTitle());
        binding.prompt.setText(idea.getPrompt());
        binding.details.removeAllViews();
        Theme theme = content.findTheme(idea.getThemeId());
        if (theme != null) {
            detail(theme.getName(), R.drawable.ic_explore);
        }
        detail(idea.getStyle().getName(), R.drawable.ic_palette);

        binding.btnUse.setOnClickListener(v -> navigator.openIdea(idea));
        binding.btnBuild.setOnClickListener(v -> navigator.open(PromptBuilderFragment.newInstance(idea.getPrompt())));
        binding.btnCopy.setOnClickListener(v -> copy(idea.getPrompt()));

        binding.earlier.removeAllViews();
        for (int daysAgo = 1; daysAgo <= EARLIER_DAYS; daysAgo++) {
            Idea earlier = DailyIdeas.forDay(ideas, today - daysAgo);
            ItemDailyBinding row = ItemDailyBinding.inflate(getLayoutInflater(), binding.earlier, false);
            Ui.loadPicture(row.thumb, earlier.getPictureUrl());
            row.day.setText(daysAgo == 1 ? getString(R.string.yesterday)
                    : dayLabel(now - daysAgo * DailyIdeas.DAY_MILLIS, 0, "EEEE"));
            row.prompt.setText(earlier.getPrompt());
            row.getRoot().setOnClickListener(v -> navigator.open(IdeaFragment.newInstance(earlier.getId())));
            binding.earlier.addView(row.getRoot());
        }

        if (animate && first) {
            // The picture settles into place
            binding.picture.setScaleX(1.06f);
            binding.picture.setScaleY(1.06f);
            binding.picture.setAlpha(0f);
            binding.picture.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(420).start();
        }
    }

    /** "Today · Tuesday, 15 December", or just the weekday for earlier days. */
    private String dayLabel(long millis, @StringRes int prefix, String skeleton) {
        Locale locale = Locale.getDefault();
        String date = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
                .format(new Date(millis));
        return prefix == 0 ? date : getString(R.string.daily_date, getString(prefix), date);
    }

    private void detail(String text, @DrawableRes int icon) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_detail_chip, binding.details, false);
        chip.setText(text);
        chip.setChipIconResource(icon);
        binding.details.addView(chip);
    }

    private void copy(String prompt) {
        ClipboardManager clipboard = ContextCompat.getSystemService(requireContext(), ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt), prompt));
            // Android 13 and later show their own confirmation
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(requireContext(), R.string.prompt_copied, Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
