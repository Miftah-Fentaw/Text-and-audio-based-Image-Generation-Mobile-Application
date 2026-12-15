package com.project.imagegeneration.presentation.view.tools;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentShapesBinding;
import com.project.imagegeneration.databinding.ItemShapeBinding;
import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;

/** Every shape an image can have, drawn to scale, with what each one suits. Picking one opens Create with it. */
public class ShapesFragment extends Fragment {

    /** The longest side of a drawn shape */
    private static final int FRAME_DP = 60;

    private FragmentShapesBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentShapesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        ImageGenerationViewModel generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        Ui.setUpHeader(this, binding.header, R.string.shapes_title);

        int longest = Ui.dp(requireContext(), FRAME_DP);
        int index = 0;
        for (AspectRatio ratio : AspectRatio.values()) {
            ItemShapeBinding item = ItemShapeBinding.inflate(getLayoutInflater(), binding.list, false);
            ViewGroup.LayoutParams frame = item.frame.getLayoutParams();
            frame.width = ratio.ratio >= 1f ? longest : Math.round(longest * ratio.ratio);
            frame.height = ratio.ratio >= 1f ? Math.round(longest / ratio.ratio) : longest;
            item.frame.setLayoutParams(frame);
            item.name.setText(ratio.label);
            item.value.setText(ratio.value);
            item.goodFor.setText(goodFor(ratio));
            Ui.show(item.chosen, ratio == generation.getRatio());
            item.getRoot().setContentDescription(getString(R.string.shape_description,
                    getString(ratio.label), ratio.value, getString(goodFor(ratio))));
            item.getRoot().setOnClickListener(v -> {
                generation.setRatio(ratio);
                navigator.openTyping(null, null);
            });
            binding.list.addView(item.getRoot());

            if (savedInstanceState == null) {
                // Each frame grows into its shape
                item.frame.setScaleX(0.4f);
                item.frame.setScaleY(0.4f);
                item.frame.setAlpha(0f);
                item.frame.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(70L * index++)
                        .setDuration(380).setInterpolator(new OvershootInterpolator(1.4f)).start();
            }
        }
    }

    @StringRes
    private static int goodFor(AspectRatio ratio) {
        switch (ratio) {
            case PORTRAIT:
                return R.string.shape_for_portrait;
            case LANDSCAPE:
                return R.string.shape_for_landscape;
            case STORY:
                return R.string.shape_for_story;
            case WIDE:
                return R.string.shape_for_wide;
            default:
                return R.string.shape_for_square;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
