package com.project.imagegeneration.presentation.view.ideas;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.chip.Chip;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentExploreBinding;
import com.project.imagegeneration.domain.model.Theme;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.IdeasViewModel;

/** Ideas to start from, which can be searched and narrowed down by theme. */
public class ExploreFragment extends Fragment {

    private FragmentExploreBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        IdeasViewModel viewModel = new ViewModelProvider(this).get(IdeasViewModel.class);
        Ui.padTop(binding.top);
        binding.btnMenu.setOnClickListener(v -> navigator.openDrawer());
        binding.btnSaved.setOnClickListener(v -> navigator.open(new SavedIdeasFragment()));

        IdeaAdapter adapter = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        binding.grid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.grid.setAdapter(adapter);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Theme theme : Theme.values()) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, binding.themes, false);
            chip.setId(View.generateViewId());
            chip.setText(theme.label);
            chip.setChecked(theme == viewModel.getTheme());
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    viewModel.setTheme(theme);
                    binding.grid.scheduleLayoutAnimation();
                }
            });
            binding.themes.addView(chip);
        }

        binding.searchBox.search.setHint(R.string.search_hint);
        binding.searchBox.search.setText(viewModel.getQuery());
        binding.searchBox.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setQuery(text.toString());
            }
        });
        Ui.onDone(binding.searchBox.search, () -> Ui.hideKeyboard(requireActivity(), binding.searchBox.search));

        Ui.setUpEmpty(binding.empty, R.string.explore_empty_title, R.string.explore_empty_message,
                R.string.create_it, () -> navigator.openTyping(viewModel.getQuery().trim(), null));
        binding.empty.emptyIcon.setImageResource(R.drawable.ic_search);
        viewModel.getResults().observe(getViewLifecycleOwner(), ideas -> {
            adapter.setIdeas(ideas);
            boolean empty = ideas.isEmpty();
            Ui.show(binding.grid, !empty);
            Ui.show(binding.emptyScroll, empty);
            Ui.show(binding.empty.getRoot(), empty);
            // Nothing to make from an empty search
            Ui.show(binding.empty.emptyAction, !viewModel.getQuery().trim().isEmpty());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
