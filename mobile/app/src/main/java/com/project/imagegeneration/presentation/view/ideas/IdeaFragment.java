package com.project.imagegeneration.presentation.view.ideas;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.res.ColorStateList;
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

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentIdeaBinding;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.ServiceLocator;

/** One prompt idea, ready to be used, copied or saved for later. */
public class IdeaFragment extends Fragment {

    private static final String ARG_ID = "id";

    private FragmentIdeaBinding binding;

    public static IdeaFragment newInstance(String ideaId) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ID, ideaId);
        IdeaFragment fragment = new IdeaFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentIdeaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        LibraryRepository library = ServiceLocator.library();
        Idea idea = ServiceLocator.ideas().findById(requireArguments().getString(ARG_ID));
        Ui.setUpHeader(this, binding.header, R.string.idea);
        if (idea == null) {
            getParentFragmentManager().popBackStack();
            return;
        }
        binding.image.setImageResource(idea.getPicture());
        binding.ideaTitle.setText(idea.getTitle());
        binding.prompt.setText(idea.getPrompt());
        detail(idea.getTheme().label, R.drawable.ic_explore);
        detail(idea.getStyle().label, R.drawable.ic_palette);

        Ui.show(binding.header.btnAction, true);
        binding.header.btnAction.setOnClickListener(v -> {
            Ui.haptic(v);
            library.toggleSavedIdea(idea.getId());
        });
        library.getSavedIdeas().observe(getViewLifecycleOwner(), savedIdeas -> {
            boolean saved = false;
            for (Idea other : savedIdeas) {
                saved |= other.getId().equals(idea.getId());
            }
            binding.header.btnAction.setImageResource(saved ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
            binding.header.btnAction.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                    saved ? R.color.brand_pink : R.color.text_primary)));
            binding.header.btnAction.setContentDescription(getString(saved ? R.string.unsave_idea : R.string.save_idea));
        });
        binding.btnUse.setOnClickListener(v -> navigator.openTyping(idea.getPrompt(), idea.getStyle()));
        binding.btnCopy.setOnClickListener(v -> copy(idea.getPrompt()));
    }

    private void detail(@StringRes int text, @DrawableRes int icon) {
        Chip chip = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.view_detail_chip, binding.details, false);
        chip.setText(text);
        chip.setChipIconResource(icon);
        binding.details.addView(chip);
    }

    private void copy(String prompt) {
        ClipboardManager clipboard = ContextCompat.getSystemService(requireContext(), ClipboardManager.class);
        if (clipboard == null) {
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt), prompt));
        // Newer versions show their own confirmation
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Ui.message(binding.getRoot(), R.string.prompt_copied, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
