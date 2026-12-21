package media.mint.app.presentation.view.tools;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import media.mint.app.R;
import media.mint.app.databinding.FragmentTipsBinding;
import media.mint.app.databinding.ItemTipBinding;
import media.mint.app.domain.model.PromptTip;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.util.ServiceLocator;

import java.util.List;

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
        Ui.setUpHeader(this, binding.header, R.string.tips_title);
        Ui.coverWhileContentLoads(this, R.string.loading_tips);

        ServiceLocator.content().observe().observe(getViewLifecycleOwner(),
                content -> showTips(content.getTips(), savedInstanceState == null));
    }

    /** One card per tip from the server, with its example before and after. */
    private void showTips(List<PromptTip> tips, boolean animate) {
        Navigator navigator = Navigator.from(this);
        boolean first = binding.list.getChildCount() == 0;
        binding.list.removeAllViews();
        for (int i = 0; i < tips.size(); i++) {
            PromptTip item = tips.get(i);
            ItemTipBinding tip = ItemTipBinding.inflate(getLayoutInflater(), binding.list, false);
            tip.number.setText(String.valueOf(i + 1));
            tip.title.setText(item.getTitle());
            tip.body.setText(item.getBody());
            tip.before.setText(item.getBefore());
            tip.after.setText(item.getAfter());
            String prompt = item.getAfter();
            tip.btnTry.setOnClickListener(v -> navigator.openTyping(prompt, null));
            binding.list.addView(tip.getRoot());

            if (animate && first && i < 4) {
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
