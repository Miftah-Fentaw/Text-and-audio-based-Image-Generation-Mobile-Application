package com.project.imagegeneration.presentation.view.ideas;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentSavedIdeasBinding;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.ServiceLocator;

/** The ideas the user kept with the heart. */
public class SavedIdeasFragment extends Fragment {

    private FragmentSavedIdeasBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSavedIdeasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.saved_ideas);

        IdeaAdapter adapter = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        binding.grid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.grid.setAdapter(adapter);

        Ui.setUpEmpty(binding.empty, R.string.saved_ideas_empty_title, R.string.saved_ideas_empty_message,
                R.string.see_ideas, () -> navigator.selectTab(Navigator.Tab.EXPLORE));
        binding.empty.emptyIcon.setImageResource(R.drawable.ic_heart);
        ServiceLocator.library().getSavedIdeas().observe(getViewLifecycleOwner(), ideas -> {
            adapter.setIdeas(ideas);
            Ui.show(binding.grid, !ideas.isEmpty());
            Ui.show(binding.empty.getRoot(), ideas.isEmpty());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
