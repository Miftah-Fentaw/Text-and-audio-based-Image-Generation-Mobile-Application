package media.mint.app.presentation.view.create;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import media.mint.app.R;
import media.mint.app.databinding.FragmentPromptBuilderBinding;
import media.mint.app.domain.model.PromptWordGroup;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Helps write a prompt: the user says what is in the picture and picks a few words for the place,
 * the light, the mood and so on. They are put together as the user goes. The words come from the
 * server's database.
 */
public class PromptBuilderFragment extends Fragment {

    private static final String ARG_START = "start";
    private static final String STATE_CHOSEN = "chosen";

    private FragmentPromptBuilderBinding binding;
    /** Ideas for what is in the picture, for Mix it up */
    private final List<String> subjects = new ArrayList<>();
    /** The place, if the server has a place group */
    @Nullable
    private PromptWordGroup place;
    /** The other groups, in the order they are joined */
    private final List<PromptWordGroup> others = new ArrayList<>();
    private final Map<String, ChipGroup> chipGroups = new HashMap<>();
    /** The chosen word of each group, by the group's id */
    private final Map<String, String> chosen = new HashMap<>();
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
        Ui.coverWhileContentLoads(this, R.string.loading_words);

        if (savedInstanceState != null) {
            Bundle saved = savedInstanceState.getBundle(STATE_CHOSEN);
            if (saved != null) {
                for (String group : saved.keySet()) {
                    chosen.put(group, saved.getString(group));
                }
            }
        } else {
            String start = getArguments() != null ? getArguments().getString(ARG_START) : null;
            if (start != null) {
                binding.etSubject.setText(start.trim());
            }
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
        ServiceLocator.content().observe().observe(getViewLifecycleOwner(), content -> showGroups(content.getPromptWords()));
    }

    /** The place first, then the other groups. Words chosen before stay chosen if they're still offered. */
    private void showGroups(List<PromptWordGroup> groups) {
        subjects.clear();
        place = null;
        others.clear();
        for (PromptWordGroup group : groups) {
            if (group.isSubjects()) {
                subjects.addAll(group.getWords());
            } else if (group.isPlace() && place == null) {
                place = group;
            } else {
                others.add(group);
            }
        }
        List<PromptWordGroup> shown = shownGroups();

        Map<String, String> kept = new HashMap<>();
        for (PromptWordGroup group : shown) {
            String word = chosen.get(group.getId());
            if (word != null && group.getWords().contains(word)) {
                kept.put(group.getId(), word);
            }
        }
        chosen.clear();
        chosen.putAll(kept);

        binding.groups.removeAllViews();
        chipGroups.clear();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (PromptWordGroup group : shown) {
            addGroup(inflater, group);
        }
        binding.tilSubject.setEndIconVisible(!subjects.isEmpty() || !shown.isEmpty());
        showPrompt(false);
    }

    private void addGroup(LayoutInflater inflater, PromptWordGroup group) {
        TextView heading = new TextView(requireContext(), null, 0, R.style.Text_Mint_Label);
        heading.setText(group.getName());
        heading.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        ViewGroup.MarginLayoutParams headingParams = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = Ui.dp(requireContext(), 20);
        headingParams.bottomMargin = Ui.dp(requireContext(), 8);
        binding.groups.addView(heading, headingParams);

        ChipGroup chips = new ChipGroup(requireContext());
        chips.setChipSpacingHorizontal(Ui.dp(requireContext(), 8));
        chips.setChipSpacingVertical(Ui.dp(requireContext(), 4));
        for (String word : group.getWords()) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chips, false);
            chip.setId(View.generateViewId());
            chip.setText(word);
            chip.setChecked(word.equals(chosen.get(group.getId())));
            chip.setOnClickListener(v -> choose(group, word.equals(chosen.get(group.getId())) ? null : word, true));
            chips.addView(chip);
        }
        chipGroups.put(group.getId(), chips);
        binding.groups.addView(chips, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** One word per group; choosing the chosen one again takes it away. Null chooses none. */
    private void choose(PromptWordGroup group, @Nullable String word, boolean byHand) {
        if (word == null) {
            chosen.remove(group.getId());
        } else {
            chosen.put(group.getId(), word);
        }
        ChipGroup chips = chipGroups.get(group.getId());
        if (chips != null) {
            List<String> words = group.getWords();
            for (int i = 0; i < chips.getChildCount() && i < words.size(); i++) {
                ((Chip) chips.getChildAt(i)).setChecked(words.get(i).equals(word));
            }
            if (byHand) {
                Ui.haptic(chips);
            }
        }
        showPrompt(true);
    }

    private List<PromptWordGroup> shownGroups() {
        List<PromptWordGroup> shown = new ArrayList<>();
        if (place != null) {
            shown.add(place);
        }
        shown.addAll(others);
        return shown;
    }

    /** A random subject with words from a few groups. */
    private void mixUp() {
        if (!subjects.isEmpty()) {
            binding.etSubject.setText(subjects.get(random.nextInt(subjects.size())));
            binding.etSubject.setSelection(binding.etSubject.length());
        }
        List<PromptWordGroup> order = shownGroups();
        Collections.shuffle(order, random);
        for (int i = 0; i < order.size(); i++) {
            PromptWordGroup group = order.get(i);
            List<String> words = group.getWords();
            choose(group, i < 3 ? words.get(random.nextInt(words.size())) : null, false);
        }
        Ui.haptic(binding.tilSubject);
    }

    private void startOver() {
        binding.etSubject.setText("");
        for (PromptWordGroup group : shownGroups()) {
            choose(group, null, false);
        }
        binding.scroll.smoothScrollTo(0, 0);
    }

    String prompt() {
        String subject = binding.etSubject.getText() == null ? "" : binding.etSubject.getText().toString();
        String[] picked = new String[1 + others.size()];
        picked[0] = place == null ? null : chosen.get(place.getId());
        for (int i = 0; i < others.size(); i++) {
            picked[i + 1] = chosen.get(others.get(i).getId());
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
        Bundle saved = new Bundle();
        for (Map.Entry<String, String> entry : chosen.entrySet()) {
            saved.putString(entry.getKey(), entry.getValue());
        }
        outState.putBundle(STATE_CHOSEN, saved);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
