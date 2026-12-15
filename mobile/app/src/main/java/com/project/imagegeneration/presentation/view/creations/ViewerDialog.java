package com.project.imagegeneration.presentation.view.creations;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.Target;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.DialogViewerBinding;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.Constants;

/** The image on its own, full screen, to pinch and zoom. A tap hides the close button. */
public class ViewerDialog extends DialogFragment {

    private static final String ARG_URL = "url";
    private static final String ARG_DESCRIPTION = "description";

    private DialogViewerBinding binding;

    public static ViewerDialog newInstance(String url, String description) {
        Bundle args = new Bundle();
        args.putString(ARG_URL, url);
        args.putString(ARG_DESCRIPTION, description);
        ViewerDialog dialog = new ViewerDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.Theme_ImageGeneration_Viewer);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogViewerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = getDialog() != null ? getDialog().getWindow() : null;
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            WindowCompat.enableEdgeToEdge(window);
            WindowCompat.getInsetsController(window, window.getDecorView()).setAppearanceLightStatusBars(false);
            WindowCompat.getInsetsController(window, window.getDecorView()).setAppearanceLightNavigationBars(false);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.insetTopMargin(binding.btnClose);
        binding.image.setContentDescription(requireArguments().getString(ARG_DESCRIPTION));
        binding.btnClose.setOnClickListener(v -> dismiss());
        binding.image.setOnTapListener(() -> Ui.fade(binding.btnClose, binding.btnClose.getVisibility() != View.VISIBLE));
        Glide.with(this)
                .load(requireArguments().getString(ARG_URL))
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .override(Target.SIZE_ORIGINAL)
                .error(R.drawable.image_error)
                .into(binding.image);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
