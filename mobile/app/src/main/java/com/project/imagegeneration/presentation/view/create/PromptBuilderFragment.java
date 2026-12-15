package com.project.imagegeneration.presentation.view.create;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentPromptBuilderBinding;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Helps write a prompt: the user says what is in the picture and picks a few words for the place,
 * the light, the mood and so on. They are put together as the user goes.
 */
public class PromptBuilderFragment extends Fragment {

    private static final String ARG_START = "start";
    private static final String STATE_CHOSEN = "chosen";

    /** The groups of words, in the order they are joined. The place follows what is in it. */
    private static final int[] GROUP_TITLES = {R.string.builder_place, R.string.builder_light,
            R.string.builder_mood, R.string.builder_colors, R.string.builder_view, R.string.builder_detail};
    private static final int[] GROUP_WORDS = {R.array.builder_places, R.array.builder_lights,
            R.array.builder_moods, R.array.builder_colors, R.array.builder_views, R.array.builder_details};

    private FragmentPromptBuilderBinding binding;
    private final String[][] words = new String[GROUP_WORDS.length][];
    private final ChipGroup[] groups = new ChipGroup[GROUP_WORDS.length];
    /** The chosen word of each group, or -1 */
    private int[] chosen = new int[GROUP_WORDS.length];
    private final Random random = new Random();

    /** @param start what is already written, to build on */
    public static PromptBuilderFragment newInstance(@Nullable String start) {
        Bundle args = new Bundle();
        args.putString(ARG_START, start);
        PromptBuilderFragment fragment = new PromptBuilderFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPromptBuilderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.builder_title);

        Arrays.fill(chosen, -1);
        if (savedInstanceState != null) {
            int[] saved = savedInstanceState.getIntArray(STATE_CHOSEN);
            if (saved != null && saved.length == chosen.length) {
                chosen = saved;
            }
        } else {
            String start = getArguments() != null ? getArguments().getString(ARG_START) : null;
            if (start != null) {
                binding.etSubject.setText(start.trim());
            }
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < GROUP_WORDS.length; i++) {
            words[i] = getResources().getStringArray(GROUP_WORDS[i]);
            addGroup(inflater, i, GROUP_TITLES[i]);
        }

        binding.etSubject.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                showPrompt(false);
            }
        });
        Ui.onDone(binding.etSubject, () -> Ui.hideKeyboard(requireActivity(), binding.etSubject));
        binding.tilSubject.setEndIconOnClickListener(v -> mixUp());
        binding.btnClear.setOnClickListener(v -> startOver());
        binding.btnUse.setOnClickListener(v -> {
            Ui.hideKeyboard(requireActivity(), binding.etSubject);
            navigator.openTyping(prompt(), null);
        });
        showPrompt(false);
    }

    private void addGroup(LayoutInflater inflater, int group, @StringRes int title) {
        TextView heading = new TextView(requireContext(), null, 0, R.style.Text_MediaHub_Label);
        heading.setText(title);
        heading.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        ViewGroup.MarginLayoutParams headingParams = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = Ui.dp(requireContext(), 20);
        headingParams.bottomMargin = Ui.dp(requireContext(), 8);
        binding.groups.addView(heading, headingParams);

        ChipGroup chips = new ChipGroup(requireContext());
        chips.setChipSpacingHorizontal(Ui.dp(requireContext(), 8));
        chips.setChipSpacingVertical(Ui.dp(requireContext(), 4));
        for (int i = 0; i < words[group].length; i++) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chips, false);
            chip.setId(View.generateViewId());
            chip.setText(words[group][i]);
            chip.setChecked(chosen[group] == i);
            int index = i;
            chip.setOnClickListener(v -> choose(group, chosen[group] == index ? -1 : index, true));
            chips.addView(chip);
        }
        groups[group] = chips;
        binding.groups.addView(chips, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** One word per group; choosing the chosen one again takes it away. */
    private void choose(int group, int index, boolean byHand) {
        chosen[group] = index;
        ChipGroup chips = groups[group];
        for (int i = 0; i < chips.getChildCount(); i++) {
            ((Chip) chips.getChildAt(i)).setChecked(i == index);
        }
        if (byHand) {
            Ui.haptic(chips);
        }
        showPrompt(true);
    }

    /** A random subject with words from a few groups. */
    private void mixUp() {
        String[] subjects = getResources().getStringArray(R.array.builder_subjects);
        binding.etSubject.setText(subjects[random.nextInt(subjects.length)]);
        binding.etSubject.setSelection(binding.etSubject.length());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < GROUP_WORDS.length; i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);
        for (int i = 0; i < order.size(); i++) {
            int group = order.get(i);
            choose(group, i < 3 ? random.nextInt(words[group].length) : -1, false);
        }
        Ui.haptic(binding.tilSubject);
    }

    private void startOver() {
        binding.etSubject.setText("");
        for (int i = 0; i < GROUP_WORDS.length; i++) {
            choose(i, -1, false);
        }
        binding.scroll.smoothScrollTo(0, 0);
    }

    String prompt() {
        String subject = binding.etSubject.getText() == null ? "" : binding.etSubject.getText().toString();
        String[] picked = new String[GROUP_WORDS.length];
        for (int group = 0; group < GROUP_WORDS.length; group++) {
            picked[group] = chosen[group] < 0 ? null : words[group][chosen[group]];
        }
        return join(subject, picked);
    }

    /**
     * What is in it, the place right after it, then the other words, with a capital first letter.
     *
     * @param picked one word per group, or null; the first group is the place
     */
    static String join(String subject, String[] picked) {
        StringBuilder prompt = new StringBuilder(subject.trim());
        for (int group = 0; group < picked.length; group++) {
            if (picked[group] == null) {
                continue;
            }
            if (prompt.length() > 0) {
                prompt.append(group == 0 ? " " : ", ");
            }
            prompt.append(picked[group]);
        }
        if (prompt.length() == 0) {
            return "";
        }
        return prompt.substring(0, 1).toUpperCase(Locale.getDefault()) + prompt.substring(1);
    }

    private void showPrompt(boolean animate) {
        String prompt = prompt();
        boolean empty = prompt.isEmpty();
        binding.preview.setText(empty ? getString(R.string.builder_preview_empty) : prompt);
        binding.preview.setTextColor(ContextCompat.getColor(requireContext(),
                empty ? R.color.text_tertiary : R.color.text_primary));
        binding.btnUse.setEnabled(!empty);
        binding.btnClear.setEnabled(!empty);
        if (animate) {
            binding.preview.animate().cancel();
            binding.preview.setAlpha(0.4f);
            binding.preview.animate().alpha(1f).setDuration(180).start();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray(STATE_CHOSEN, chosen);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
