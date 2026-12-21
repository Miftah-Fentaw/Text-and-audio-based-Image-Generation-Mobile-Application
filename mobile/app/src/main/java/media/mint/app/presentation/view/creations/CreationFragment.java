package media.mint.app.presentation.view.creations;

import android.Manifest;
import android.app.WallpaperManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import media.mint.app.R;
import media.mint.app.data.media.ImageExporter;
import media.mint.app.data.media.ImageFiles;
import media.mint.app.databinding.FragmentCreationBinding;
import media.mint.app.databinding.ViewActionBinding;
import media.mint.app.domain.model.GenerationRequest;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.presentation.view.Motion;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Rows;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.util.Constants;
import media.mint.app.util.Dates;
import media.mint.app.util.ServiceLocator;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** One generated image, right after it was made or from the gallery. */
public class CreationFragment extends Fragment {

    private static final String ARG_ID = "id";
    private static final String ARG_JUST_MADE = "just_made";
    private static final String STATE_REVEALED = "revealed";
    private static final String VIEWER = "viewer";

    private final ActivityResultLauncher<String> storagePermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    save();
                } else {
                    showMessage(R.string.storage_denied);
                }
            });

    private FragmentCreationBinding binding;
    private LoadingOverlay loading;
    private Navigator navigator;
    private ImageGenerationViewModel generation;
    private String creationId;
    @Nullable
    private HistoryItem creation;
    private boolean favorite;
    private boolean revealed;
    @Nullable
    private String shownUrl;

    public static CreationFragment newInstance(String creationId) {
        return newInstance(creationId, false);
    }

    /** @param justMade whether the image was made a moment ago, which shows it with a little flourish */
    public static CreationFragment newInstance(String creationId, boolean justMade) {
        Bundle args = new Bundle();
        args.putString(ARG_ID, creationId);
        args.putBoolean(ARG_JUST_MADE, justMade);
        CreationFragment fragment = new CreationFragment();
        fragment.setArguments(args);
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
        navigator = Navigator.from(this);
        loading = LoadingOverlay.attach(this);
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        creationId = requireArguments().getString(ARG_ID);
        revealed = savedInstanceState != null && savedInstanceState.getBoolean(STATE_REVEALED);
        Ui.padTop(binding.top);
        // Opened from a card, the image grows out of it once it has loaded
        ViewCompat.setTransitionName(binding.image, Motion.nameFor(creationId));
        if (savedInstanceState == null && getSharedElementEnterTransition() != null) {
            postponeEnterTransition(700, TimeUnit.MILLISECONDS);
        }

        binding.btnBack.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.btnDelete.setOnClickListener(v -> confirmDelete());
        binding.image.setOnClickListener(v -> openViewer());
        binding.btnFull.setOnClickListener(v -> openViewer());
        action(binding.btnSave, R.drawable.ic_download, R.string.save_image, this::requestSave);
        action(binding.btnShare, R.drawable.ic_share, R.string.share_image, this::share);
        action(binding.btnEdit, R.drawable.ic_edit, R.string.edit_prompt, this::edit);
        action(binding.btnCopy, R.drawable.ic_copy, R.string.copy_prompt, this::copyPrompt);
        binding.btnCopy.action.setContentDescription(getString(R.string.copy_prompt_description));
        action(binding.btnWallpaper, R.drawable.ic_wallpaper, R.string.wallpaper, this::chooseWallpaper);
        binding.btnAgain.setOnClickListener(v -> generateAgain());

        ServiceLocator.library().getCreations().observe(getViewLifecycleOwner(), this::onCreationsChanged);
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), this::showFavorite);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REVEALED, true);
    }

    private void action(ViewActionBinding action, @DrawableRes int icon, @StringRes int label, Runnable onClick) {
        action.actionIcon.setImageResource(icon);
        action.actionLabel.setText(label);
        action.action.setContentDescription(getString(label));
        action.action.setOnClickListener(v -> onClick.run());
    }

    private void onCreationsChanged(List<HistoryItem> creations) {
        HistoryItem found = null;
        for (HistoryItem item : creations) {
            if (item.getId().equals(creationId)) {
                found = item;
                break;
            }
        }
        if (found == null) {
            // Deleted here, or the gallery was cleared
            if (creation == null) {
                showMessage(R.string.image_missing);
            }
            getParentFragmentManager().popBackStack();
            return;
        }
        creation = found;
        show(found);
    }

    private void show(HistoryItem item) {
        GenerationRequest request = GenerationRequest.from(item);
        binding.prompt.setText(request.getPrompt());
        binding.image.setContentDescription(item.getPromptText());
        binding.image.setRatio(item.getRatio().ratio);
        Ui.show(binding.leftOutGroup, item.getNegativePrompt() != null);
        binding.leftOut.setText(item.getNegativePrompt());

        binding.details.removeAllViews();
        if (item.getModelName() != null) {
            detail(item.getModelName(), R.drawable.ic_model);
        }
        detail(item.getStyle().getName(), R.drawable.ic_palette);
        detail(item.getRatio().label, item.getRatio().icon);
        detail(item.isFromVoice() ? R.string.made_by_voice : R.string.made_by_typing,
                item.isFromVoice() ? R.drawable.ic_mic : R.drawable.ic_keyboard);
        detail(Dates.toDisplay(item.getCreatedAt()), R.drawable.ic_info);

        Rows.toggle(binding.rowShare, R.drawable.ic_public, R.string.show_in_explore, shareSummary(item),
                item.isPublic(), this::setShared);

        if (!item.getImageUrl().equals(shownUrl)) {
            loadImage(item.getImageUrl());
        }
    }

    private CharSequence shareSummary(HistoryItem item) {
        if (!item.isPublic()) {
            return getString(R.string.share_off_summary);
        }
        int hearts = item.getFavoriteCount();
        return hearts == 0 ? getString(R.string.share_on_summary)
                : getResources().getQuantityString(R.plurals.share_on_hearts, hearts, hearts);
    }

    /** Anyone can see a shared image in Explore, with its prompt, so sharing asks first. */
    private void setShared(boolean shared) {
        Rows.setChecked(binding.rowShare, !shared);
        if (!shared) {
            applyShared(false);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.share_question)
                .setMessage(R.string.share_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.share_confirm, (dialog, which) -> applyShared(true))
                .show();
    }

    private void applyShared(boolean shared) {
        if (binding != null) {
            Rows.setChecked(binding.rowShare, shared);
        }
        ServiceLocator.library().setShared(creationId, shared, new LibraryRepository.Result() {
            @Override
            public void onSuccess() {
                showMessage(shared ? R.string.shared_now : R.string.private_now);
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null) {
                    Ui.message(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void detail(@StringRes int text, @DrawableRes int icon) {
        detail(getString(text), icon);
    }

    private void detail(CharSequence text, @DrawableRes int icon) {
        Chip chip = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.view_detail_chip, binding.details, false);
        chip.setText(text);
        chip.setChipIconResource(icon);
        binding.details.addView(chip);
    }

    private void loadImage(String url) {
        shownUrl = url;
        boolean reveal = requireArguments().getBoolean(ARG_JUST_MADE) && !revealed;
        if (reveal) {
            binding.image.setAlpha(0f);
        }
        Glide.with(this).load(url)
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                @NonNull Target<Drawable> target, boolean isFirstResource) {
                        startPostponedEnterTransition();
                        if (binding != null) {
                            binding.image.setAlpha(1f);
                            binding.image.setOnClickListener(v -> loadImage(url));
                            showMessage(R.string.image_retry);
                        }
                        shownUrl = null;
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Drawable resource, @NonNull Object model,
                                                   Target<Drawable> target, @NonNull DataSource dataSource,
                                                   boolean isFirstResource) {
                        startPostponedEnterTransition();
                        if (binding != null) {
                            binding.image.setOnClickListener(v -> openViewer());
                            if (reveal) {
                                reveal();
                            }
                        }
                        return false;
                    }
                })
                .into(binding.image);
    }

    /** The new image grows in while a brand ring pulses out from its edge. */
    private void reveal() {
        revealed = true;
        Ui.haptic(binding.image);
        binding.image.setScaleX(0.9f);
        binding.image.setScaleY(0.9f);
        binding.image.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(550)
                .setInterpolator(new OvershootInterpolator(1.2f)).start();
        binding.glow.setVisibility(View.VISIBLE);
        binding.glow.setAlpha(1f);
        binding.glow.setScaleX(0.92f);
        binding.glow.setScaleY(0.92f);
        binding.glow.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setStartDelay(250).setDuration(900)
                .setInterpolator(new DecelerateInterpolator()).withEndAction(() -> {
                    if (binding != null) {
                        binding.glow.setVisibility(View.GONE);
                    }
                }).start();
    }

    private void showFavorite(Set<String> favorites) {
        favorite = favorites.contains(creationId);
        binding.btnFavorite.setImageResource(favorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        binding.btnFavorite.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                favorite ? R.color.accent : R.color.text_primary)));
        binding.btnFavorite.setContentDescription(getString(favorite ? R.string.remove_favorite : R.string.add_favorite));
    }

    private void toggleFavorite() {
        Ui.haptic(binding.btnFavorite);
        binding.btnFavorite.animate().scaleX(1.25f).scaleY(1.25f).setDuration(120).withEndAction(() -> {
            if (binding != null) {
                binding.btnFavorite.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
            }
        }).start();
        ServiceLocator.library().toggleFavorite(creationId);
    }

    private void openViewer() {
        if (creation != null && getChildFragmentManager().findFragmentByTag(VIEWER) == null) {
            ViewerDialog.newInstance(creation.getImageUrl(), creation.getPromptText())
                    .show(getChildFragmentManager(), VIEWER);
        }
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_creation_title)
                .setMessage(R.string.delete_creation_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    View main = requireActivity().findViewById(R.id.main);
                    // Deleted on the server too, or at the next sync when the server can't be reached now
                    ServiceLocator.library().removeCreation(creationId);
                    if (main != null) {
                        Ui.message(main, R.string.image_deleted, Snackbar.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void edit() {
        if (creation == null) {
            return;
        }
        GenerationRequest request = GenerationRequest.from(creation);
        generation.prepare(request);
        navigator.openTyping(request.getPrompt(), request.getStyle());
    }

    private void generateAgain() {
        if (creation == null) {
            return;
        }
        if (generation.isGenerating()) {
            navigator.selectTab(Navigator.Tab.CREATE);
            return;
        }
        Ui.haptic(binding.btnAgain);
        generation.generateAgain(GenerationRequest.from(creation));
        navigator.selectTab(Navigator.Tab.CREATE);
    }

    private void copyPrompt() {
        if (creation == null) {
            return;
        }
        ClipboardManager clipboard = ContextCompat.getSystemService(requireContext(), ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt),
                    GenerationRequest.from(creation).getPrompt()));
            // Android 13 and later show their own confirmation
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                showMessage(R.string.prompt_copied);
            }
        }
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
        if (creation == null) {
            return;
        }
        loading.show(R.string.image_saving);
        ImageFiles.saveToPhotos(requireContext(), creation.getImageUrl(), success -> {
            loading.hide();
            showMessage(success ? R.string.image_saved : R.string.image_failed);
        });
    }

    private void share() {
        if (creation == null) {
            return;
        }
        Context app = requireContext().getApplicationContext();
        Uri[] shared = new Uri[1];
        loading.show(R.string.loading_preparing_image);
        ImageFiles.withFile(app, creation.getImageUrl(),
                file -> shared[0] = ImageExporter.prepareForSharing(app, file),
                success -> {
                    loading.hide();
                    if (success && shared[0] != null && binding != null) {
                        openShareSheet(shared[0]);
                    } else {
                        showMessage(R.string.image_failed);
                    }
                });
    }

    private void openShareSheet(Uri uri) {
        Intent intent = new Intent(Intent.ACTION_SEND)
                .setType(requireContext().getContentResolver().getType(uri))
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, creation != null ? GenerationRequest.from(creation).getPrompt() : null)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Gives the share sheet itself access, so it can show a preview
        intent.setClipData(ClipData.newRawUri(null, uri));
        startActivity(Intent.createChooser(intent, getString(R.string.share_image)));
    }

    /** Sets the image as the wallpaper of the home screen, the lock screen or both. */
    private void chooseWallpaper() {
        if (creation == null) {
            return;
        }
        int[] targets = {WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK,
                WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK};
        String[] names = {getString(R.string.wallpaper_home), getString(R.string.wallpaper_lock),
                getString(R.string.wallpaper_both)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.wallpaper_title)
                .setItems(names, (dialog, which) -> setWallpaper(targets[which]))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void setWallpaper(int which) {
        if (creation == null) {
            return;
        }
        loading.show(R.string.wallpaper_setting);
        Context app = requireContext().getApplicationContext();
        ImageFiles.withFile(app, creation.getImageUrl(), file -> {
            try (InputStream in = new FileInputStream(file)) {
                WallpaperManager.getInstance(app).setStream(in, null, true, which);
            }
        }, success -> {
            loading.hide();
            showMessage(success ? R.string.wallpaper_set : R.string.wallpaper_failed);
        });
    }

    private void showMessage(@StringRes int message) {
        if (binding != null) {
            Ui.message(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
