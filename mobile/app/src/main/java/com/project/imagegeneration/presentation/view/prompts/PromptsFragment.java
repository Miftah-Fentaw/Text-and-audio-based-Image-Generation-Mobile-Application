package com.project.imagegeneration.presentation.view.prompts;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentPromptsBinding;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.adapter.PromptAdapter;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Every prompt used before, newest first. Tapping one opens it, with its style and shape, to create again. */
public class PromptsFragment extends Fragment {

    private FragmentPromptsBinding binding;
    private PromptAdapter adapter;
    private List<PromptAdapter.Entry> entries = Collections.emptyList();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPromptsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.prompts_title);

        adapter = new PromptAdapter(entry -> {
            Ui.hideKeyboard(requireActivity(), binding.searchBox.search);
            GenerationRequest request = GenerationRequest.from(entry.latest);
            navigator.openTyping(entry.prompt, request.getStyle());
        }, this::copy);
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        binding.searchBox.search.setHint(R.string.prompts_search_hint);
        binding.searchBox.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                update();
            }
        });
        Ui.onDone(binding.searchBox.search, () -> Ui.hideKeyboard(requireActivity(), binding.searchBox.search));

        ServiceLocator.library().getCreations().observe(getViewLifecycleOwner(), creations -> {
            entries = group(creations);
            update();
        });
    }

    /** The same prompt used again is one entry; the newest image stands for it. */
    static List<PromptAdapter.Entry> group(List<HistoryItem> creations) {
        Map<String, HistoryItem> latest = new LinkedHashMap<>();
        Map<String, String> prompts = new LinkedHashMap<>();
        Map<String, Integer> uses = new LinkedHashMap<>();
        for (HistoryItem item : creations) {
            String prompt = GenerationRequest.from(item).getPrompt().trim();
            if (prompt.isEmpty()) {
                continue;
            }
            String key = prompt.toLowerCase(Locale.ROOT);
            if (!latest.containsKey(key)) {
                // The list is newest first
                latest.put(key, item);
                prompts.put(key, prompt);
                uses.put(key, 0);
            }
            uses.put(key, uses.get(key) + 1);
        }
        List<PromptAdapter.Entry> entries = new ArrayList<>();
        for (Map.Entry<String, HistoryItem> entry : latest.entrySet()) {
            String key = entry.getKey();
            entries.add(new PromptAdapter.Entry(prompts.get(key), entry.getValue(), uses.get(key)));
        }
        return entries;
    }

    private void update() {
        if (binding == null) {
            return;
        }
        CharSequence typed = binding.searchBox.search.getText();
        String query = typed == null ? "" : typed.toString().trim().toLowerCase(Locale.ROOT);
        List<PromptAdapter.Entry> shown = new ArrayList<>();
        for (PromptAdapter.Entry entry : entries) {
            if (matches(entry.prompt.toLowerCase(Locale.ROOT), query)) {
                shown.add(entry);
            }
        }
        adapter.submitList(shown);

        boolean none = entries.isEmpty();
        Ui.show(binding.searchBox.getRoot(), !none);
        Ui.show(binding.list, !shown.isEmpty());
        Ui.show(binding.empty.getRoot(), shown.isEmpty());
        if (none) {
            Ui.setUpEmpty(binding.empty, R.string.prompts_empty_title, R.string.prompts_empty_message,
                    R.string.create_first, () -> Navigator.from(this).openTyping(null, null));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_history);
        } else if (shown.isEmpty()) {
            Ui.setUpEmpty(binding.empty, R.string.prompts_no_match_title, R.string.prompts_no_match_message,
                    R.string.clear_search, () -> binding.searchBox.search.setText(""));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_search);
        }
    }

    private static boolean matches(String text, String query) {
        if (query.isEmpty()) {
            return true;
        }
        for (String word : query.split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private void copy(PromptAdapter.Entry entry) {
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt), entry.prompt));
        // Android 13 and later shows its own note when something is copied
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Ui.message(binding.getRoot(), R.string.prompt_copied, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}
