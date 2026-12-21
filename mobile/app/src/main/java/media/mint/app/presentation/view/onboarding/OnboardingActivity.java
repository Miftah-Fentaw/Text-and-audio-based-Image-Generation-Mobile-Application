package media.mint.app.presentation.view.onboarding;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import media.mint.app.R;
import media.mint.app.databinding.ActivityOnboardingBinding;
import media.mint.app.databinding.ItemOnboardingBinding;
import media.mint.app.databinding.ViewStyleTileBinding;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.auth.AuthActivity;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What the app does, in three pages. Shown before the first log in, and again from the help screen. */
public class OnboardingActivity extends AppCompatActivity {

    private static final String EXTRA_REPLAY = "replay";

    private static final int[][] PAGES = {
            {R.string.onboarding_imagine_title, R.string.onboarding_imagine_message},
            {R.string.onboarding_speak_title, R.string.onboarding_speak_message},
            {R.string.onboarding_style_title, R.string.onboarding_style_message},
    };

    private ActivityOnboardingBinding binding;
    private boolean replay;

    /** Shows the pages again for someone who already uses the app. */
    public static void replay(Context context) {
        context.startActivity(new Intent(context, OnboardingActivity.class).putExtra(EXTRA_REPLAY, true));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.goEdgeToEdge(this);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.padSystemBars(binding.root);

        replay = getIntent().getBooleanExtra(EXTRA_REPLAY, false);

        binding.pager.setAdapter(new PageAdapter());
        binding.dots.setCount(PAGES.length);
        binding.pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrolled(int position, float offset, int offsetPixels) {
                binding.dots.setPosition(position + offset);
            }

            @Override
            public void onPageSelected(int position) {
                updateButtons(position);
            }
        });
        updateButtons(0);

        binding.btnNext.setOnClickListener(v -> {
            int page = binding.pager.getCurrentItem();
            if (page < PAGES.length - 1) {
                binding.pager.setCurrentItem(page + 1);
            } else {
                finishOnboarding();
            }
        });
        binding.btnSkip.setOnClickListener(v -> finishOnboarding());
    }

    private void updateButtons(int position) {
        boolean last = position == PAGES.length - 1;
        binding.btnNext.setText(last ? (replay ? R.string.got_it : R.string.get_started) : R.string.next);
        binding.btnNext.setIconResource(last ? 0 : R.drawable.ic_arrow_forward);
        binding.btnSkip.animate().alpha(last ? 0f : 1f).setDuration(150).start();
        binding.btnSkip.setEnabled(!last);
        binding.pager.setContentDescription(getString(R.string.page_position, position + 1, PAGES.length));
    }

    private void finishOnboarding() {
        if (!replay) {
            ServiceLocator.preferences().setOnboardingComplete();
            AuthActivity.open(this, false);
        }
        finish();
    }

    private static class PageAdapter extends RecyclerView.Adapter<PageHolder> {

        @NonNull
        @Override
        public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PageHolder(ItemOnboardingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull PageHolder holder, int position) {
            holder.bind(position);
        }

        @Override
        public int getItemCount() {
            return PAGES.length;
        }

        @Override
        public int getItemViewType(int position) {
            return position;
        }

        @Override
        public void onViewAttachedToWindow(@NonNull PageHolder holder) {
            holder.start();
        }

        @Override
        public void onViewDetachedFromWindow(@NonNull PageHolder holder) {
            holder.stop();
        }
    }

    /** Each page plays a small loop while it can be seen. */
    private static class PageHolder extends RecyclerView.ViewHolder {

        /** The styles shown first, when the server offers them */
        private static final String[] FAVORITE_STYLES = {"photo", "watercolor", "3d", "pixel_art"};
        /** Until the styles have loaded, photos stand in, without names */
        private static final int[] STAND_INS = {R.drawable.wall_peak, R.drawable.wall_blossom,
                R.drawable.wall_balloon, R.drawable.wall_neon};

        private final ItemOnboardingBinding binding;
        private final ViewStyleTileBinding[] tiles;
        private final Random random = new Random();
        private final Runnable typer = this::type;
        private final Runnable cycler = this::cycleStyles;
        private int page;
        private int step;

        PageHolder(ItemOnboardingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            tiles = new ViewStyleTileBinding[]{binding.style1, binding.style2, binding.style3, binding.style4};
            // On short screens the tiles shrink to fit the space above the words
            binding.art.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                int needed = binding.styles.getHeight();
                float scale = needed > 0 ? Math.min(1f, (b - t) / (float) needed) : 1f;
                binding.styles.setScaleX(scale);
                binding.styles.setScaleY(scale);
            });
        }

        void bind(int page) {
            this.page = page;
            binding.title.setText(PAGES[page][0]);
            binding.message.setText(PAGES[page][1]);
            Ui.show(binding.wall, page == 0);
            Ui.show(binding.voice, page == 1);
            Ui.show(binding.styles, page == 2);
            Ui.show(binding.fade, page == 0);
            if (page == 0) {
                binding.wall.setPictures(R.drawable.wall_neon, R.drawable.wall_leopard, R.drawable.wall_balloon,
                        R.drawable.wall_boat, R.drawable.wall_peak, R.drawable.wall_coffee,
                        R.drawable.wall_blossom, R.drawable.wall_santorini, R.drawable.wall_rock,
                        R.drawable.wall_cafe, R.drawable.wall_lily, R.drawable.wall_bridge);
            } else if (page == 2) {
                List<ImageStyle> styles = pickStyles(ServiceLocator.content().getContent().getStyles());
                for (int i = 0; i < tiles.length; i++) {
                    if (i < styles.size()) {
                        Ui.loadPicture(tiles[i].picture, styles.get(i).getPictureUrl());
                        tiles[i].label.setText(styles.get(i).getName());
                        Ui.show(tiles[i].label, true);
                    } else {
                        tiles[i].picture.setImageResource(STAND_INS[i]);
                        Ui.show(tiles[i].label, false);
                    }
                }
            }
        }

        /** Four styles with pictures: the favourites first, then any others. */
        private static List<ImageStyle> pickStyles(List<ImageStyle> offered) {
            List<ImageStyle> picked = new ArrayList<>();
            for (String id : FAVORITE_STYLES) {
                for (ImageStyle style : offered) {
                    if (style.getId().equals(id) && style.getPictureUrl() != null) {
                        picked.add(style);
                    }
                }
            }
            for (ImageStyle style : offered) {
                if (picked.size() >= 4) {
                    break;
                }
                if (!picked.contains(style) && !style.isAuto() && style.getPictureUrl() != null) {
                    picked.add(style);
                }
            }
            return picked.size() >= 4 ? picked.subList(0, 4) : new ArrayList<>();
        }

        void start() {
            stop();
            step = 0;
            if (page == 1) {
                binding.orb.setListening(true);
                type();
            } else if (page == 2) {
                cycleStyles();
            }
        }

        void stop() {
            itemView.removeCallbacks(typer);
            itemView.removeCallbacks(cycler);
            binding.orb.setListening(false);
        }

        /** Writes the example out a few letters at a time, as if it were being heard. */
        private void type() {
            String sample = itemView.getContext().getString(R.string.onboarding_voice_sample);
            if (step <= sample.length()) {
                binding.voiceText.setText(sample.substring(0, step));
                binding.orb.setLevel(0.25f + random.nextFloat() * 0.75f);
                step += 2;
                itemView.postDelayed(typer, 70);
            } else {
                binding.orb.setLevel(0f);
                step = 0;
                itemView.postDelayed(typer, 2200);
            }
        }

        private void cycleStyles() {
            for (int i = 0; i < tiles.length; i++) {
                tiles[i].tile.setSelected(i == step % tiles.length);
            }
            step++;
            itemView.postDelayed(cycler, 1100);
        }
    }
}
