package com.project.imagegeneration.presentation.view.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentHomeBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.presentation.adapter.CreationAdapter;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.adapter.StyleAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.creations.CreationFragment;
import com.project.imagegeneration.presentation.view.ideas.IdeaFragment;
import com.project.imagegeneration.presentation.view.intro.IntroActivity;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;

/** Where every image starts: type it, say it, pick a style or borrow an idea. */
public class HomeFragment extends Fragment {

    private static final int COLUMNS = 3;
    private static final int IDEAS_SHOWN = 6;

    private FragmentHomeBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);

        // The box on this screen only leads to the real one in Create
        Ui.padTop(binding.promptBar.header);
        binding.promptBar.etSearch.setHint(R.string.prompt_hint);
        binding.promptBar.etSearch.setFocusable(false);
        binding.promptBar.etSearch.setOnClickListener(v -> navigator.openTyping(null, null));
        binding.promptBar.btnSearch.setImageResource(R.drawable.ic_sparkle);
        binding.promptBar.btnSearch.setContentDescription(getString(R.string.create_image));
        binding.promptBar.btnSearch.setOnClickListener(v -> navigator.openTyping(null, null));
        binding.promptBar.btnMenu.setOnClickListener(v -> navigator.openMenu());

        binding.banner.setOnClickListener(v -> IntroActivity.open(requireContext()));
        binding.cardType.setOnClickListener(v -> navigator.openTyping(null, null));
        binding.cardSay.setOnClickListener(v -> navigator.openSpeaking());

        binding.recyclerStyles.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        binding.recyclerStyles.setAdapter(new StyleAdapter(style -> navigator.openTyping(null, style)));

        CreationAdapter latest = new CreationAdapter(item -> navigator.open(CreationFragment.newInstance(item)));
        binding.recyclerLatest.setLayoutManager(new GridLayoutManager(requireContext(), COLUMNS));
        binding.recyclerLatest.setAdapter(latest);
        binding.btnGallery.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        ServiceLocator.library().getCreations().observe(getViewLifecycleOwner(), items -> {
            List<HistoryItem> newest = items.subList(0, Math.min(COLUMNS, items.size()));
            latest.setItems(newest);
            Ui.show(binding.latest, !newest.isEmpty());
        });

        List<Idea> all = ServiceLocator.ideas().getIdeas();
        IdeaAdapter ideas = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        ideas.setIdeas(all.subList(0, Math.min(IDEAS_SHOWN, all.size())));
        binding.recyclerIdeas.setLayoutManager(new GridLayoutManager(requireContext(), COLUMNS));
        binding.recyclerIdeas.setAdapter(ideas);
        binding.btnIdeas.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.EXPLORE));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
