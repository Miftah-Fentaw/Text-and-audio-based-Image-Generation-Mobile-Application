package media.mint.app.presentation.view.styles;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import media.mint.app.R;
import media.mint.app.databinding.FragmentStylesBinding;
import media.mint.app.presentation.adapter.StyleCardAdapter;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.util.ServiceLocator;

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
        Ui.coverWhileContentLoads(this, R.string.loading_styles);
        ImageGenerationViewModel generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);

        StyleCardAdapter adapter = new StyleCardAdapter(generation.getStyle(), style -> {
            Ui.haptic(binding.grid);
            navigator.openTyping(null, style);
        });
        GridLayoutManager layout = new GridLayoutManager(requireContext(), 2);
        binding.grid.setLayoutManager(layout);
        binding.grid.setAdapter(adapter);
        ServiceLocator.content().observe().observe(getViewLifecycleOwner(), content -> adapter.setStyles(content.getStyles()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
