package media.mint.app.presentation.view.explore;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import media.mint.app.R;
import media.mint.app.data.media.ImageExporter;
import media.mint.app.data.media.ImageFiles;
import media.mint.app.databinding.FragmentPublicImageBinding;
import media.mint.app.databinding.ViewActionBinding;
import media.mint.app.domain.model.PublicImage;
import media.mint.app.domain.repository.FeedRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.creations.ViewerDialog;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.util.Constants;
import media.mint.app.util.Dates;
import media.mint.app.util.ServiceLocator;

import java.util.Set;

/**
 * An image someone shared, with the prompt that made it. The prompt can be used to make one like
 * it, the author's other images are a tap away, and an image that breaks the rules can be reported.
 */
public class PublicImageFragment extends Fragment {

    /** Fragment result: an image was reported, so lists can drop it. */
    public static final String RESULT_REPORTED = "image_reported";
    public static final String RESULT_ID = "id";

    private static final String ARG_ID = "id";
    private static final String VIEWER = "viewer";
    /** As the server knows them */
    private static final String[] REASONS = {"sexual", "violent", "hateful", "harassment", "spam", "other"};
    private static final int[] REASON_LABELS = {R.string.report_sexual, R.string.report_violent,
            R.string.report_hateful, R.string.report_harassment, R.string.report_spam, R.string.report_other};

    private FragmentPublicImageBinding binding;
    private LoadingOverlay loading;
    private Navigator navigator;
    private final FeedRepository feed = ServiceLocator.feed();
    private String imageId;
    @Nullable
    private PublicImage image;
    @Nullable
    private String shownUrl;
    private boolean favorite;

    public static PublicImageFragment newInstance(String id) {
        PublicImageFragment fragment = new PublicImageFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, id);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPublicImageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        loading = LoadingOverlay.attach(this);
        imageId = requireArguments().getString(ARG_ID, "");
        Ui.padTop(binding.top);

        binding.btnBack.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.image.setOnClickListener(v -> openViewer());
        binding.btnFull.setOnClickListener(v -> openViewer());
        binding.authorRow.setOnClickListener(v -> openAuthor());
        binding.btnUse.setOnClickListener(v -> usePrompt());
        action(binding.btnCopy, R.drawable.ic_copy, R.string.copy_prompt, this::copyPrompt);
        binding.btnCopy.action.setContentDescription(getString(R.string.copy_prompt_description));
        action(binding.btnShare, R.drawable.ic_share, R.string.share_image, this::share);
        action(binding.btnGallery, R.drawable.ic_image, R.string.open_in_gallery,
                () -> navigator.openCreation(imageId));
        action(binding.btnReport, R.drawable.ic_flag, R.string.report, this::chooseReason);

        PublicImage known = feed.peek(imageId);
        if (known != null) {
            show(known);
        }
        load();
        Ui.onReconnect(getViewLifecycleOwner(), () -> {
            if (image == null) {
                load();
            }
        });
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), this::showFavorite);
    }

    private void action(ViewActionBinding action, @DrawableRes int icon, @StringRes int label, Runnable onClick) {
        action.actionIcon.setImageResource(icon);
        action.actionLabel.setText(label);
        action.action.setContentDescription(getString(label));
        action.action.setOnClickListener(v -> onClick.run());
    }

    private void load() {
        if (image == null) {
            loading.show(R.string.loading_image);
            Ui.show(binding.emptyScroll, false);
        }
        feed.getImage(imageId, new ImageRepository.Callback<PublicImage>() {
            @Override
            public void onSuccess(PublicImage result) {
                if (binding != null) {
                    show(result);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (binding == null) {
                    return;
                }
                loading.hide();
                if (image == null) {
                    showProblem(errorMessage);
                }
            }
        });
    }

    private void showProblem(String message) {
        Ui.show(binding.scroll, false);
        Ui.show(binding.emptyScroll, true);
        Ui.setUpEmpty(binding.empty, R.string.public_image_missing, R.string.public_image_missing, R.string.retry,
                this::load);
        binding.empty.emptyMessage.setText(message);
        binding.empty.emptyIcon.setImageResource(R.drawable.ic_cloud_off);
    }

    private void show(PublicImage shown) {
        image = shown;
        loading.hide();
        Ui.show(binding.emptyScroll, false);
        Ui.show(binding.scroll, true);

        binding.image.setRatio(shown.getRatio().ratio);
        binding.image.setContentDescription(shown.getPrompt());
        binding.prompt.setText(shown.getPrompt());
        Ui.show(binding.leftOutGroup, shown.getNegativePrompt() != null && !shown.getNegativePrompt().isEmpty());
        binding.leftOut.setText(shown.getNegativePrompt());

        binding.avatar.setUser(shown.getAuthor());
        binding.author.setText(shown.isMine() ? getString(R.string.by_you, shown.getAuthorName()) : shown.getAuthorName());
        binding.published.setText(shown.getPublishedAt() != null
                ? getString(R.string.shared_on, Dates.toDisplay(shown.getPublishedAt())) : null);
        binding.authorRow.setContentDescription(getString(R.string.author_description, shown.getAuthorName()));

        // Their own image is in the gallery; other people's can be reported
        Ui.show(binding.btnGallery.action, shown.isMine());
        Ui.show(binding.btnReport.action, !shown.isMine());

        binding.details.removeAllViews();
        if (shown.getModelName() != null) {
            detail(shown.getModelName(), R.drawable.ic_model);
        }
        detail(shown.getStyle().getName(), R.drawable.ic_palette);
        detail(getString(shown.getRatio().label), shown.getRatio().icon);
        if (shown.isFromVoice()) {
            detail(getString(R.string.made_by_voice), R.drawable.ic_mic);
        }
        showFavorite(ServiceLocator.library().getFavorites().getValue());

        if (!shown.getImageUrl().equals(shownUrl)) {
            shownUrl = shown.getImageUrl();
            Glide.with(this).load(shown.getImageUrl())
                    .thumbnail(Glide.with(this).load(shown.getThumbnailUrl()))
                    .timeout(Constants.IMAGE_TIMEOUT_MS)
                    .placeholder(R.color.image_placeholder)
                    .error(R.drawable.image_error)
                    .into(binding.image);
        }
    }

    private void detail(CharSequence text, @DrawableRes int icon) {
        Chip chip = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.view_detail_chip, binding.details, false);
        chip.setText(text);
        chip.setChipIconResource(icon);
        binding.details.addView(chip);
    }

    // Hearts

    private void showFavorite(@Nullable Set<String> favorites) {
        if (binding == null) {
            return;
        }
        favorite = favorites != null && favorites.contains(imageId);
        binding.btnFavorite.setImageResource(favorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        binding.btnFavorite.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                favorite ? R.color.accent : R.color.text_primary)));
        binding.btnFavorite.setContentDescription(getString(favorite ? R.string.remove_favorite : R.string.add_favorite));
        if (image != null) {
            int hearts = image.favoriteCountWith(favorite);
            binding.hearts.setText(String.valueOf(hearts));
            binding.hearts.setContentDescription(getResources().getQuantityString(R.plurals.hearts, hearts, hearts));
        }
    }

    private void toggleFavorite() {
        Ui.haptic(binding.btnFavorite);
        binding.btnFavorite.animate().scaleX(1.25f).scaleY(1.25f).setDuration(120).withEndAction(() -> {
            if (binding != null) {
                binding.btnFavorite.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
            }
        }).start();
        ServiceLocator.library().toggleFavorite(imageId);
    }

    // What can be done with it

    private void usePrompt() {
        if (image == null) {
            return;
        }
        ImageGenerationViewModel generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        if (generation.isGenerating()) {
            Ui.message(binding.getRoot(), R.string.wait_for_image, Snackbar.LENGTH_SHORT).show();
            return;
        }
        generation.prepare(image.toRequest());
        navigator.openTyping(image.getPrompt(), image.getStyle());
    }

    private void openAuthor() {
        if (image != null && !image.getAuthorId().isEmpty()) {
            navigator.open(CreatorFragment.newInstance(image.getAuthorId(), image.getAuthorName()));
        }
    }

    private void openViewer() {
        if (image != null && getChildFragmentManager().findFragmentByTag(VIEWER) == null) {
            ViewerDialog.newInstance(image.getImageUrl(), image.getPrompt()).show(getChildFragmentManager(), VIEWER);
        }
    }

    private void copyPrompt() {
        if (image == null) {
            return;
        }
        ClipboardManager clipboard = ContextCompat.getSystemService(requireContext(), ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt), image.getPrompt()));
            // Android 13 and later show their own confirmation
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Ui.message(binding.getRoot(), R.string.prompt_copied, Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    private void share() {
        if (image == null) {
            return;
        }
        Context app = requireContext().getApplicationContext();
        String prompt = image.getPrompt();
        Uri[] shared = new Uri[1];
        loading.show(R.string.loading_preparing_image);
        ImageFiles.withFile(app, image.getImageUrl(),
                file -> shared[0] = ImageExporter.prepareForSharing(app, file),
                success -> {
                    if (binding == null) {
                        return;
                    }
                    loading.hide();
                    if (success && shared[0] != null) {
                        Intent intent = new Intent(Intent.ACTION_SEND)
                                .setType(requireContext().getContentResolver().getType(shared[0]))
                                .putExtra(Intent.EXTRA_STREAM, shared[0])
                                .putExtra(Intent.EXTRA_TEXT, prompt)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        intent.setClipData(ClipData.newRawUri(null, shared[0]));
                        startActivity(Intent.createChooser(intent, getString(R.string.share_image)));
                    } else {
                        Ui.message(binding.getRoot(), R.string.image_failed, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    // Reporting

    private void chooseReason() {
        String[] labels = new String[REASONS.length];
        for (int i = 0; i < REASONS.length; i++) {
            labels[i] = getString(REASON_LABELS[i]);
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_title)
                .setItems(labels, (dialog, which) -> report(REASONS[which]))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void report(String reason) {
        feed.report(imageId, reason, new ImageRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded()) {
                    return;
                }
                Bundle bundle = new Bundle();
                bundle.putString(RESULT_ID, imageId);
                getParentFragmentManager().setFragmentResult(RESULT_REPORTED, bundle);
                View main = getActivity() != null ? getActivity().findViewById(R.id.main) : null;
                if (main != null) {
                    Ui.message(main, R.string.reported, Snackbar.LENGTH_LONG).show();
                }
                getParentFragmentManager().popBackStack();
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null) {
                    Ui.message(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
