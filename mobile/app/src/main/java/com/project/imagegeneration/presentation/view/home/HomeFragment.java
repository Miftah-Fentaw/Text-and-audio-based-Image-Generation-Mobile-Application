package com.project.imagegeneration.presentation.view.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentHomeBinding;
import com.project.imagegeneration.databinding.ViewSectionBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.presentation.adapter.CreationAdapter;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.adapter.StyleAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.ideas.IdeaFragment;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;
import java.util.Random;

/** Where the app opens: a quick way to start, the styles, the latest images and some ideas. */
public class HomeFragment extends Fragment {

    private static final int RECENT_COUNT = 10;
    private static final int IDEA_COUNT = 6;

    private FragmentHomeBinding binding;
    private Navigator navigator;
    @Nullable
    private ObjectAnimator sparkle;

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
        setUpHero();
        setUpStyles();
        setUpRecent();
        setUpIdeas();
    }

    private void showUser() {
        User user = ServiceLocator.auth().getCurrentUser();
        binding.greeting.setText(Ui.greeting());
        if (user != null) {
            String[] names = user.getName().trim().split("\\s+");
            binding.name.setText(names[0]);
            binding.avatar.setText(user.getInitials());
        }
        binding.avatar.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.PROFILE));
    }

    private void setUpHero() {
        binding.promptBox.setOnClickListener(v -> navigator.openTyping(null, null));
        binding.btnMic.setOnClickListener(v -> navigator.openSpeaking());
        binding.btnSpeak.setOnClickListener(v -> navigator.openSpeaking());
        binding.btnSurprise.setOnClickListener(v -> {
            List<Idea> ideas = ServiceLocator.ideas().getIdeas();
            Idea idea = ideas.get(new Random().nextInt(ideas.size()));
            Ui.haptic(v);
            navigator.openTyping(idea.getPrompt(), idea.getStyle());
        });

        sparkle = ObjectAnimator.ofFloat(binding.heroSparkle, View.ROTATION, 0f, 360f);
        sparkle.setDuration(14_000);
        sparkle.setRepeatCount(ValueAnimator.INFINITE);
        sparkle.setInterpolator(new LinearInterpolator());
        sparkle.start();
    }

    private void setUpStyles() {
        section(binding.stylesSection, R.string.styles, null);
        binding.styles.setAdapter(new StyleAdapter(style -> navigator.openTyping(null, style)));
    }

    private void setUpRecent() {
        section(binding.recentSection, R.string.recent_creations, () -> navigator.selectTab(Navigator.Tab.GALLERY));
        CreationAdapter adapter = new CreationAdapter(true,
                item -> navigator.openCreation(item.getId()), null);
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
        if (sparkle != null) {
            sparkle.cancel();
        }
        binding = null;
    }
}
