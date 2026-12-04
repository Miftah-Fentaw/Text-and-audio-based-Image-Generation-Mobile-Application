package com.project.imagegeneration.presentation.view.creations;

import android.Manifest;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.media.ImageExporter;
import com.project.imagegeneration.databinding.FragmentCreationBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.Constants;
import com.project.imagegeneration.util.Dates;
import com.project.imagegeneration.util.ServiceLocator;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** One generated image, right after it was made or from the list of creations. */
public class CreationFragment extends Fragment {

    private static final String ARG_ID = "id";
    private static final String ARG_PROMPT = "prompt";
    private static final String ARG_URL = "url";
    private static final String ARG_DATE = "date";
    private static final String ARG_VOICE = "voice";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String> storagePermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    save();
                } else {
                    showMessage(R.string.storage_denied);
                }
            });

    private String imageUrl;
    private FragmentCreationBinding binding;

    public static CreationFragment newInstance(HistoryItem creation) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ID, creation.getId());
        arguments.putString(ARG_PROMPT, creation.getPromptText());
        arguments.putString(ARG_URL, creation.getImageUrl());
        arguments.putString(ARG_DATE, creation.getCreatedAt());
        arguments.putBoolean(ARG_VOICE, creation.isFromVoice());
        CreationFragment fragment = new CreationFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.creation);
        String prompt = requireArguments().getString(ARG_PROMPT);
        imageUrl = requireArguments().getString(ARG_URL);

        binding.prompt.setText(prompt);
        boolean fromVoice = requireArguments().getBoolean(ARG_VOICE);
        binding.date.setText(getString(fromVoice ? R.string.made_by_voice : R.string.made_by_typing,
                Dates.toDisplay(requireArguments().getString(ARG_DATE))));
        binding.image.setContentDescription(prompt);
        showImage();

        Ui.show(binding.header.btnAction, true);
        binding.header.btnAction.setImageResource(R.drawable.ic_delete);
        binding.header.btnAction.setContentDescription(getString(R.string.delete));
        binding.header.btnAction.setOnClickListener(v -> confirmDelete());
        binding.btnSave.setOnClickListener(v -> requestSave());
        binding.btnShare.setOnClickListener(v -> share());
        binding.btnAgain.setOnClickListener(v -> navigator.openTyping(prompt, ImageStyle.ANY));
    }

    private void showImage() {
        binding.image.setOnClickListener(null);
        binding.image.setClickable(false);
        Glide.with(this).load(imageUrl)
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.peach)
                .error(R.drawable.image_error)
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                @NonNull Target<Drawable> target, boolean isFirstResource) {
                        if (binding != null) {
                            binding.image.setOnClickListener(v -> showImage());
                            showMessage(R.string.image_retry);
                        }
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Drawable resource, @NonNull Object model,
                                                   Target<Drawable> target, @NonNull DataSource dataSource,
                                                   boolean isFirstResource) {
                        return false;
                    }
                })
                .into(binding.image);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.delete_creation_question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    ServiceLocator.library().removeCreation(requireArguments().getString(ARG_ID));
                    getParentFragmentManager().popBackStack();
                })
                .show();
    }

    private void requestSave() {
        // Newer versions let an app add its own images without permission
        boolean needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED;
        if (needsPermission) {
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        } else {
            save();
        }
    }

    private void save() {
        Context context = requireContext().getApplicationContext();
        withImageFile(file -> {
            try {
                ImageExporter.saveToGallery(context, file);
                showMessage(R.string.image_saved);
            } catch (IOException e) {
                showMessage(R.string.image_failed);
            }
        });
    }

    private void share() {
        Context context = requireContext().getApplicationContext();
        withImageFile(file -> {
            try {
                Uri uri = ImageExporter.prepareForSharing(context, file);
                onScreen(() -> openShareSheet(uri));
            } catch (IOException e) {
                showMessage(R.string.image_failed);
            }
        });
    }

    private void openShareSheet(Uri uri) {
        Intent intent = new Intent(Intent.ACTION_SEND)
                .setType(requireContext().getContentResolver().getType(uri))
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Gives the share sheet itself access, so it can show a preview
        intent.setClipData(ClipData.newRawUri(null, uri));
        startActivity(Intent.createChooser(intent, getString(R.string.share_image)));
    }

    /** Runs the action in the background with the original file, from the cache when possible. */
    private void withImageFile(Consumer<File> action) {
        Glide.with(this).asFile().load(imageUrl).timeout(Constants.IMAGE_TIMEOUT_MS).into(new CustomTarget<File>() {
            @Override
            public void onResourceReady(@NonNull File file, @Nullable Transition<? super File> transition) {
                executor.execute(() -> action.accept(file));
            }

            @Override
            public void onLoadFailed(@Nullable Drawable errorDrawable) {
                showMessage(R.string.image_failed);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {
            }
        });
    }

    private void showMessage(@StringRes int message) {
        onScreen(() -> Ui.message(binding.getRoot(), message, Snackbar.LENGTH_LONG).show());
    }

    /** Runs on the main thread, unless the user has left this screen. */
    private void onScreen(Runnable action) {
        View root = getView();
        if (root != null) {
            root.post(() -> {
                if (binding != null) {
                    action.run();
                }
            });
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
