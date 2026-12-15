package com.project.imagegeneration.presentation.view.tools;

import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentTipsBinding;
import com.project.imagegeneration.databinding.ItemTipBinding;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;

/** Small changes that make better images, each with a weak prompt, a better one, and a way to try it. */
public class TipsFragment extends Fragment {

    private FragmentTipsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTipsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.tips_title);

        Resources resources = getResources();
        String[] titles = resources.getStringArray(R.array.tip_titles);
        String[] bodies = resources.getStringArray(R.array.tip_bodies);
        String[] before = resources.getStringArray(R.array.tip_before);
        String[] after = resources.getStringArray(R.array.tip_after);
        for (int i = 0; i < titles.length; i++) {
            ItemTipBinding tip = ItemTipBinding.inflate(getLayoutInflater(), binding.list, false);
            tip.number.setText(String.valueOf(i + 1));
            tip.title.setText(titles[i]);
            tip.body.setText(bodies[i]);
            tip.before.setText(before[i]);
            tip.after.setText(after[i]);
            String prompt = after[i];
            tip.btnTry.setOnClickListener(v -> navigator.openTyping(prompt, null));
            binding.list.addView(tip.getRoot());

            if (savedInstanceState == null && i < 4) {
                View card = tip.getRoot();
                card.setAlpha(0f);
                card.setTranslationY(Ui.dp(requireContext(), 20));
                card.animate().alpha(1f).translationY(0f).setStartDelay(60L * i).setDuration(300)
                        .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
