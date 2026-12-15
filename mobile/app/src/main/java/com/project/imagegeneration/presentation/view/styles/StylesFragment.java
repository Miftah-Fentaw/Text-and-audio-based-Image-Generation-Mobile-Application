package com.project.imagegeneration.presentation.view.styles;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentStylesBinding;
import com.project.imagegeneration.presentation.adapter.StyleCardAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;

/** Every style with a picture and a line about the look. Tapping one opens create with it. */
public class StylesFragment extends Fragment {

    private FragmentStylesBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStylesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.styles_title);
        ImageGenerationViewModel generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);

        StyleCardAdapter adapter = new StyleCardAdapter(generation.getStyle(), style -> {
            Ui.haptic(binding.grid);
            navigator.openTyping(null, style);
        });
        GridLayoutManager layout = new GridLayoutManager(requireContext(), 2);
        binding.grid.setLayoutManager(layout);
        binding.grid.setAdapter(adapter);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
