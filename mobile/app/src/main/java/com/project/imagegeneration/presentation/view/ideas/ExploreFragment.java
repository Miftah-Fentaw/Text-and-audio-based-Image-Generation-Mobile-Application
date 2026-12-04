package com.project.imagegeneration.presentation.view.ideas;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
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

/** Prompt ideas by theme, with a search that matches while typing. */
public class ExploreFragment extends Fragment {

    private IdeasViewModel viewModel;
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
        viewModel = new ViewModelProvider(this).get(IdeasViewModel.class);

        Ui.padTop(binding.searchBar.header);
        binding.searchBar.btnMenu.setOnClickListener(v -> navigator.openMenu());
        setUpSearch();
        setUpChips();

        IdeaAdapter adapter = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        binding.recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.recycler.setAdapter(adapter);
        Ui.setUpEmpty(binding.empty, R.string.explore_empty_title, R.string.explore_empty_message,
                R.string.create_it, () -> navigator.openTyping(viewModel.getQuery().trim(), null));

        viewModel.getResults().observe(getViewLifecycleOwner(), ideas -> {
            adapter.setIdeas(ideas);
            Ui.show(binding.empty.getRoot(), ideas.isEmpty());
        });
    }

    private void setUpSearch() {
        binding.searchBar.etSearch.setText(viewModel.getQuery());
        binding.searchBar.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                // Also called while the fragment restores its views
                if (!text.toString().equals(viewModel.getQuery())) {
                    viewModel.setQuery(text.toString());
                }
            }
        });
        // Results update while typing, so searching only needs to reveal them
        binding.searchBar.btnSearch.setOnClickListener(v -> hideKeyboard());
        binding.searchBar.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
            }
            return true;
        });
    }

    private void hideKeyboard() {
        binding.searchBar.etSearch.clearFocus();
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.searchBar.etSearch)
                .hide(WindowInsetsCompat.Type.ime());
    }

    private void setUpChips() {
        for (Theme theme : Theme.values()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_chip, binding.chips, false);
            chip.setId(View.generateViewId());
            chip.setText(theme.label);
            chip.setChecked(theme == viewModel.getTheme());
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    viewModel.setTheme(theme);
                }
            });
            binding.chips.addView(chip);
            if (chip.isChecked()) {
                Ui.scrollIntoView(binding.chipsRow, chip);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
