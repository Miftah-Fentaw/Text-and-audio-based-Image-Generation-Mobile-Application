package com.project.imagegeneration.presentation.view.tools;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.GridLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentToolsBinding;
import com.project.imagegeneration.databinding.ItemToolBinding;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.create.PromptBuilderFragment;
import com.project.imagegeneration.presentation.view.creations.GalleryFragment;
import com.project.imagegeneration.presentation.view.ideas.SavedIdeasFragment;
import com.project.imagegeneration.presentation.view.prompts.PromptsFragment;
import com.project.imagegeneration.presentation.view.styles.StylesFragment;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;
import java.util.Random;

/** The Tools tab: helpers for writing prompts, the library, and ideas, as a grid of cards. */
public class ToolsFragment extends Fragment {

    private FragmentToolsBinding binding;
    private Navigator navigator;
    /** Cards rise in one after another */
    private int shown;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentToolsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        Ui.padTop(binding.top);
        binding.btnMenu.setOnClickListener(v -> navigator.openDrawer());
        binding.featured.setOnClickListener(v -> navigator.open(PromptBuilderFragment.newInstance(null)));
        boolean animate = savedInstanceState == null;

        add(binding.gridWrite, R.drawable.ic_magic, R.string.builder_title, R.string.tool_builder,
                () -> navigator.open(PromptBuilderFragment.newInstance(null)), animate);
        add(binding.gridWrite, R.drawable.ic_lightbulb, R.string.tips_title, R.string.tool_tips,
                () -> navigator.open(new TipsFragment()), animate);
        add(binding.gridWrite, R.drawable.ic_palette, R.string.styles_title, R.string.tool_styles,
                () -> navigator.open(new StylesFragment()), animate);
        add(binding.gridWrite, R.drawable.ic_aspect, R.string.shapes_title, R.string.tool_shapes,
                () -> navigator.open(new ShapesFragment()), animate);

        add(binding.gridLibrary, R.drawable.ic_history, R.string.prompts_title, R.string.tool_prompts,
                () -> navigator.open(new PromptsFragment()), animate);
        add(binding.gridLibrary, R.drawable.ic_heart_outline, R.string.favorites, R.string.tool_favorites,
                () -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_FAVORITES)), animate);
        add(binding.gridLibrary, R.drawable.ic_bookmark, R.string.saved_ideas, R.string.tool_ideas,
                () -> navigator.open(new SavedIdeasFragment()), animate);
        add(binding.gridLibrary, R.drawable.ic_chart, R.string.stats_title, R.string.tool_stats,
                () -> navigator.open(new StatsFragment()), animate);

        add(binding.gridInspire, R.drawable.ic_calendar, R.string.daily_title, R.string.tool_daily,
                () -> navigator.open(new DailyPromptFragment()), animate);
        add(binding.gridInspire, R.drawable.ic_shuffle, R.string.surprise_me, R.string.tool_surprise,
                this::surprise, animate);
        add(binding.gridInspire, R.drawable.ic_explore, R.string.explore, R.string.tool_explore,
                () -> navigator.selectTab(Navigator.Tab.EXPLORE), animate);
        add(binding.gridInspire, R.drawable.ic_mic, R.string.speak, R.string.tool_speak,
                navigator::openSpeaking, animate);
    }

    private void add(GridLayout grid, @DrawableRes int icon, @StringRes int name, @StringRes int description,
                     Runnable onClick, boolean animate) {
        ItemToolBinding tool = ItemToolBinding.inflate(getLayoutInflater(), grid, false);
        tool.toolIcon.setImageResource(icon);
        tool.toolName.setText(name);
        tool.toolDescription.setText(description);
        tool.getRoot().setOnClickListener(v -> onClick.run());

        // Two even columns with a gap between them and under each row
        int index = grid.getChildCount();
        int gap = Ui.dp(requireContext(), 6);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(index / 2), GridLayout.spec(index % 2, 1f));
        params.width = 0;
        params.setMargins(index % 2 == 0 ? 0 : gap, 0, index % 2 == 0 ? gap : 0, gap * 2);
        grid.addView(tool.getRoot(), params);

        if (animate) {
            View card = tool.getRoot();
            card.setAlpha(0f);
            card.setTranslationY(Ui.dp(requireContext(), 16));
            card.animate().alpha(1f).translationY(0f).setStartDelay(40L * shown++).setDuration(260)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
    }

    private void surprise() {
        List<Idea> ideas = ServiceLocator.ideas().getIdeas();
        Idea idea = ideas.get(new Random().nextInt(ideas.size()));
        navigator.openTyping(idea.getPrompt(), idea.getStyle());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
