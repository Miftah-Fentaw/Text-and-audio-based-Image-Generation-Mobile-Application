package com.project.imagegeneration.presentation.view.home;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentHomeBinding;
import com.project.imagegeneration.databinding.ViewQuickActionBinding;
import com.project.imagegeneration.databinding.ViewSectionBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.usecase.DailyIdeas;
import com.project.imagegeneration.presentation.adapter.CreationAdapter;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.adapter.StyleAdapter;
import com.project.imagegeneration.presentation.view.Motion;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.create.PromptBuilderFragment;
import com.project.imagegeneration.presentation.view.ideas.IdeaFragment;
import com.project.imagegeneration.presentation.view.profile.ProfileFragment;
import com.project.imagegeneration.presentation.view.styles.StylesFragment;
import com.project.imagegeneration.presentation.view.tools.DailyPromptFragment;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;
import java.util.Random;

/** Where the app opens: a prompt bar, four ways to start, the prompt of the day, styles, recent images and ideas. */
public class HomeFragment extends Fragment {

    private static final int RECENT_COUNT = 10;
    private static final int IDEA_COUNT = 6;
    /** How long each example prompt stays in the prompt bar */
    private static final long HINT_MILLIS = 3800;

    private FragmentHomeBinding binding;
    private Navigator navigator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int hint;

    /** Shows example prompts in the bar one after another, so an empty bar gives ideas. */
    private final Runnable nextHint = new Runnable() {
        @Override
        public void run() {
            if (binding == null) {
                return;
            }
            List<Idea> ideas = ServiceLocator.ideas().getIdeas();
            hint = (hint + 1) % ideas.size();
            String text = ideas.get(hint).getPrompt();
            binding.promptHint.animate().alpha(0f).translationY(-Ui.dp(requireContext(), 6)).setDuration(180)
                    .withEndAction(() -> {
                        if (binding == null) {
                            return;
                        }
                        binding.promptHint.setText(text);
                        binding.promptHint.setTranslationY(Ui.dp(requireContext(), 6));
                        binding.promptHint.animate().alpha(1f).translationY(0f).setDuration(220).start();
                    }).start();
            handler.postDelayed(this, HINT_MILLIS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        Ui.padTop(binding.top);

        showUser();
        setUpPromptBar();
        setUpQuickActions();
        setUpDaily();
        setUpStyles();
        setUpRecent();
        // Coming back from an image, wait for the cards so it can shrink back into its own
        Motion.waitForList(this, binding.recent);
        setUpIdeas();
    }

    @Override
    public void onResume() {
        super.onResume();
        handler.postDelayed(nextHint, HINT_MILLIS);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(nextHint);
    }

    private void showUser() {
        User user = ServiceLocator.auth().getCurrentUser();
        binding.greeting.setText(Ui.greeting());
        if (user != null) {
            binding.name.setText(user.getFirstName());
            binding.avatar.setUser(user);
        }
        binding.btnMenu.setOnClickListener(v -> navigator.openDrawer());
        binding.avatar.setOnClickListener(v -> navigator.open(new ProfileFragment()));
    }

    private void setUpPromptBar() {
        binding.promptBar.setOnClickListener(v -> navigator.openTyping(null, null));
        binding.btnMic.setOnClickListener(v -> navigator.openSpeaking());
    }

    private void setUpQuickActions() {
        quickAction(binding.actionType, R.drawable.ic_keyboard, R.string.quick_type,
                () -> navigator.openTyping(null, null));
        quickAction(binding.actionSpeak, R.drawable.ic_mic, R.string.speak, navigator::openSpeaking);
        quickAction(binding.actionBuild, R.drawable.ic_magic, R.string.quick_build,
                () -> navigator.open(PromptBuilderFragment.newInstance(null)));
        quickAction(binding.actionSurprise, R.drawable.ic_shuffle, R.string.surprise_me, () -> {
            List<Idea> ideas = ServiceLocator.ideas().getIdeas();
            Idea idea = ideas.get(new Random().nextInt(ideas.size()));
            navigator.openTyping(idea.getPrompt(), idea.getStyle());
        });
    }

    private static void quickAction(ViewQuickActionBinding action, @DrawableRes int icon, @StringRes int label,
                                    Runnable onClick) {
        action.actionIcon.setImageResource(icon);
        action.actionLabel.setText(label);
        action.action.setContentDescription(action.action.getContext().getString(label));
        action.action.setOnClickListener(v -> {
            Ui.haptic(v);
            onClick.run();
        });
    }

    private void setUpDaily() {
        Idea idea = DailyIdeas.today(ServiceLocator.ideas().getIdeas());
        binding.dailyPicture.setImageResource(idea.getPicture());
        binding.dailyPrompt.setText(idea.getPrompt());
        binding.daily.setOnClickListener(v -> navigator.open(new DailyPromptFragment()));
    }

    private void setUpStyles() {
        section(binding.stylesSection, R.string.styles, () -> navigator.open(new StylesFragment()));
        binding.styles.setAdapter(new StyleAdapter(style -> navigator.openTyping(null, style)));
    }

    private void setUpRecent() {
        section(binding.recentSection, R.string.recent_creations, () -> navigator.selectTab(Navigator.Tab.GALLERY));
        CreationAdapter adapter = new CreationAdapter(true,
                (item, card) -> navigator.openCreation(item.getId(), card), null);
        binding.recent.setAdapter(adapter);
        binding.recentEmpty.setOnClickListener(v -> navigator.openTyping(null, null));

        ServiceLocator.library().getCreations().observe(getViewLifecycleOwner(), creations -> {
            List<HistoryItem> latest = creations.subList(0, Math.min(RECENT_COUNT, creations.size()));
            adapter.setItems(latest);
            Ui.show(binding.recent, !latest.isEmpty());
            Ui.show(binding.recentEmpty, latest.isEmpty());
            Ui.show(binding.recentSection.sectionAction, !latest.isEmpty());
        });
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), adapter::setFavorites);
    }

    private void setUpIdeas() {
        section(binding.ideasSection, R.string.inspiration, () -> navigator.selectTab(Navigator.Tab.EXPLORE));
        IdeaAdapter adapter = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        binding.ideas.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.ideas.setAdapter(adapter);
        List<Idea> ideas = ServiceLocator.ideas().getIdeas();
        adapter.setIdeas(ideas.subList(0, Math.min(IDEA_COUNT, ideas.size())));
    }

    private static void section(ViewSectionBinding section, @StringRes int title, @Nullable Runnable onSeeAll) {
        section.sectionTitle.setText(title);
        Ui.show(section.sectionAction, onSeeAll != null);
        if (onSeeAll != null) {
            section.sectionAction.setOnClickListener(v -> onSeeAll.run());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(nextHint);
        binding = null;
    }
}
