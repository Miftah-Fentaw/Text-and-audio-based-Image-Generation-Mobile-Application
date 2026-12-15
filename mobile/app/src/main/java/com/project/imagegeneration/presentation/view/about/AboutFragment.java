package com.project.imagegeneration.presentation.view.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentAboutBinding;
import com.project.imagegeneration.databinding.ItemFaqBinding;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;

/** What the app is, and answers to common questions. */
public class AboutFragment extends Fragment {

    private static final int[][] QUESTIONS = {
            {R.string.help_type_title, R.string.help_type_message},
            {R.string.help_say_title, R.string.help_say_message},
            {R.string.help_style_title, R.string.help_style_message},
            {R.string.help_prompt_title, R.string.help_prompt_message},
            {R.string.help_find_title, R.string.help_find_message},
            {R.string.help_time_title, R.string.help_time_message},
    };

    private FragmentAboutBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAboutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.about);
        binding.version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
        binding.btnHow.setOnClickListener(v -> OnboardingActivity.replay(requireContext()));

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int[] question : QUESTIONS) {
            ItemFaqBinding item = ItemFaqBinding.inflate(inflater, binding.questions, false);
            item.question.setText(question[0]);
            item.answer.setText(question[1]);
            setOpen(item, false);
            item.questionRow.setOnClickListener(v -> setOpen(item, item.answer.getVisibility() != View.VISIBLE));
            binding.questions.addView(item.getRoot());
        }
    }

    private void setOpen(ItemFaqBinding item, boolean open) {
        Ui.show(item.answer, open);
        item.arrow.animate().rotation(open ? 180f : 0f).setDuration(200).start();
        ViewCompat.setStateDescription(item.questionRow, getString(open ? R.string.expanded : R.string.collapsed));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
