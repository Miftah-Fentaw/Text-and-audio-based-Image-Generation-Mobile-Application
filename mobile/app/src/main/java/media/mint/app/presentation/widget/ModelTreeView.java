package media.mint.app.presentation.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;

import media.mint.app.R;
import media.mint.app.databinding.ItemModelBubbleBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The models as round bubbles, each hanging on a string from the model button above, in two columns
 * that lean towards the middle. {@link #open} drops the strings and grows the bubbles at their
 * ends; {@link #close} reels everything back up, the chosen one last. In between they sway a little.
 *
 * <p>Sits in a scroll view, for more bubbles than fit. The two columns keep their shape while it
 * scrolls: a bubble moves along the curve, shrinks into the button at the top, and grows out of
 * nothing at the bottom, so none is ever cut off.
 */
public class ModelTreeView extends ViewGroup {

    // Opening: every row starts a little after the one above it
    private static final long OPEN_MS = 460;
    private static final long OPEN_ROW_MS = 28;
    // Closing: the lowest row goes first, and the chosen bubble last
    private static final long CLOSE_MS = 300;
    private static final long CLOSE_ROW_MS = 20;
    private static final long CHOSEN_LAST_MS = 80;
    /** Until here a string has only a dot at its end; then the bubble grows out of it. */
    private static final float DOT_UNTIL = 0.28f;

    // The sway: one round trip, and how far to each side
    private static final long SWAY_MS = 4200;
    private static final float SWAY_DP = 1.5f;

    private static final int BUBBLE_DP = 108;
    private static final int ROW_GAP_DP = 14;
    private static final int STRING_GAP_DP = 8;
    /** From the edge of the screen to the top bubbles, the same as the cards on Create */
    private static final int SIDE_DP = 20;
    /** From the middle to the lowest bubbles, for the strings to pass */
    private static final int MIDDLE_DP = 26;
    private static final int TOP_DP = 22;
    private static final int BOTTOM_DP = 20;

    private static final Interpolator SETTLE = new OvershootInterpolator(1.1f);
    private static final Interpolator SPREAD = new DecelerateInterpolator(1.4f);
    private static final Interpolator REEL_IN = new AccelerateInterpolator(1.3f);

    /** One bubble, and how far it is on its way from the button: 0 at the button, 1 in its place */
    private static class Node {
        final AiModel model;
        final ItemModelBubbleBinding binding;
        float centerY;
        float across;
        float down;
        float scale;
        // Where it was when it started to close
        float fromAcross;
        float fromDown;
        float fromScale;

        Node(AiModel model, ItemModelBubbleBinding binding) {
            this.model = model;
            this.binding = binding;
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private final Paint string = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int readyColor;
    private final int unusableColor;
    private final int chosenColor;
    private final int bubble;

    @Nullable
    private String chosenId;
    @Nullable
    private Consumer<AiModel> onPick;
    @Nullable
    private Consumer<AiModel> onUnusable;
    @Nullable
    private ValueAnimator animator;
    @Nullable
    private ValueAnimator swaying;
    /** Where the sway is, from 0 to a full turn */
    private float sway;
    private int scrolled;
    private boolean closing;

    public ModelTreeView(@NonNull Context context) {
        this(context, null);
    }

    public ModelTreeView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setClipChildren(false);
        string.setStyle(Paint.Style.STROKE);
        string.setStrokeCap(Paint.Cap.ROUND);
        readyColor = ContextCompat.getColor(context, R.color.text_tertiary);
        unusableColor = ContextCompat.getColor(context, R.color.outline_strong);
        chosenColor = ContextCompat.getColor(context, R.color.accent);
        bubble = Ui.dp(context, BUBBLE_DP);
    }

    /** @param onUnusable for a model the server has no key for, which can't be picked */
    public void setListeners(Consumer<AiModel> onPick, Consumer<AiModel> onUnusable) {
        this.onPick = onPick;
        this.onUnusable = onUnusable;
    }

    public boolean isEmpty() {
        return nodes.isEmpty();
    }

    public void setModels(List<AiModel> models, @Nullable AiModel chosen) {
        stop();
        removeAllViews();
        nodes.clear();
        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (AiModel model : models) {
            ItemModelBubbleBinding binding = ItemModelBubbleBinding.inflate(inflater, this, false);
            Node node = new Node(model, binding);
            binding.mark.setText(markOf(model));
            binding.name.setText(model.getName());
            binding.bubble.setContentDescription(describe(model));
            binding.bubble.setOnClickListener(v -> tapped(node));
            nodes.add(node);
            addView(binding.getRoot());
        }
        setChosen(chosen);
        settle();
    }

    public void setChosen(@Nullable AiModel chosen) {
        chosenId = chosen != null ? chosen.getId() : null;
        for (Node node : nodes) {
            boolean usable = node.model.isAvailable();
            boolean isChosen = isChosen(node);
            node.binding.bubble.setSelected(isChosen);
            node.binding.bubble.setBackgroundResource(usable ? R.drawable.bg_bubble : R.drawable.bg_bubble_off);
            ViewCompat.setElevation(node.binding.bubble, usable ? Ui.dp(getContext(), 3) : 0);
            node.binding.mark.setBackgroundResource(isChosen ? R.drawable.bg_mark_chosen
                    : usable ? R.drawable.bg_circle_accent : R.drawable.bg_mark_off);
            node.binding.mark.setTextColor(ContextCompat.getColor(getContext(),
                    isChosen ? R.color.brand : usable ? R.color.accent : R.color.text_tertiary));
            node.binding.name.setTextColor(ContextCompat.getColor(getContext(),
                    isChosen ? R.color.on_brand : usable ? R.color.text_primary : R.color.text_tertiary));
            Ui.show(node.binding.check, isChosen);
            Ui.show(node.binding.block, !usable);
            ViewCompat.setStateDescription(node.binding.bubble, isChosen ? getContext().getString(R.string.chosen) : null);
        }
        invalidate();
    }

    /** Stands for the model's maker: the first letter of its name. */
    public static String markOf(AiModel model) {
        String provider = model.getProvider();
        return provider.isEmpty() ? "•" : provider.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private boolean isChosen(Node node) {
        return node.model.isAvailable() && node.model.getId().equals(chosenId);
    }

    /** "Imagen 4, Google, Not set up · add GEMINI_API_KEY to the server's .env" */
    private String describe(AiModel model) {
        Resources res = getResources();
        String state = model.isAvailable() ? res.getString(model.getSpeedLabel())
                : model.getNeeds() != null ? res.getString(R.string.model_needs, model.getNeeds())
                : res.getString(R.string.model_not_set_up);
        return model.getName() + ", " + model.getProvider() + ", " + state;
    }

    private void tapped(Node node) {
        if (closing) {
            return;
        }
        if (node.model.isAvailable()) {
            if (onPick != null) {
                onPick.accept(node.model);
            }
            return;
        }
        float shake = Ui.dp(getContext(), 5);
        ObjectAnimator.ofFloat(node.binding.bubble, View.TRANSLATION_X, 0, shake, -shake, shake / 2, -shake / 2, 0)
                .setDuration(320)
                .start();
        if (onUnusable != null) {
            onUnusable.accept(node.model);
        }
    }

    /** How far the scroll view is scrolled, so the strings keep starting right under the button. */
    public void setScrolled(int scrolled) {
        this.scrolled = scrolled;
        place();
    }

    // Moving

    /** Drops the strings from the button and grows the bubbles at their ends. */
    public void open() {
        stop();
        if (nodes.isEmpty() || Ui.animationsOff(getContext())) {
            settle();
            return;
        }
        long total = OPEN_MS + OPEN_ROW_MS * ((nodes.size() - 1) / 2);
        for (Node node : nodes) {
            node.across = 0;
            node.down = 0;
            node.scale = 0;
        }
        place();
        startSwaying();
        run(total, time -> {
            for (int i = 0; i < nodes.size(); i++) {
                Node node = nodes.get(i);
                float at = part(time, OPEN_ROW_MS * (i / 2), OPEN_MS);
                node.down = SETTLE.getInterpolation(at);
                node.across = SPREAD.getInterpolation(after(at, 0.12f));
                float grown = after(at, DOT_UNTIL);
                node.scale = grown > 0 ? SETTLE.getInterpolation(grown) : 0;
            }
        }, null);
    }

    /** Reels the strings back into the button, then runs {@code then}. Returns how long it takes. */
    public long close(Runnable then) {
        stop();
        closing = true;
        if (nodes.isEmpty() || Ui.animationsOff(getContext())) {
            then.run();
            return 0;
        }
        int lastRow = (nodes.size() - 1) / 2;
        long total = CLOSE_MS + CLOSE_ROW_MS * lastRow + CHOSEN_LAST_MS;
        for (Node node : nodes) {
            node.fromAcross = node.across;
            node.fromDown = node.down;
            node.fromScale = node.scale;
        }
        run(total, time -> {
            for (int i = 0; i < nodes.size(); i++) {
                Node node = nodes.get(i);
                long start = isChosen(node) ? total - CLOSE_MS : CLOSE_ROW_MS * (lastRow - i / 2);
                float left = 1 - REEL_IN.getInterpolation(part(time, start, CLOSE_MS));
                node.across = node.fromAcross * left;
                node.down = node.fromDown * left;
                node.scale = node.fromScale * after(left, DOT_UNTIL);
            }
        }, then);
        return total;
    }

    /** Everything hangs, so it never quite stops moving. */
    private void startSwaying() {
        if (swaying != null) {
            return;
        }
        swaying = ValueAnimator.ofFloat(0, (float) (2 * Math.PI));
        swaying.setDuration(SWAY_MS);
        swaying.setInterpolator(new LinearInterpolator());
        swaying.setRepeatCount(ValueAnimator.INFINITE);
        swaying.addUpdateListener(a -> {
            sway = (Float) a.getAnimatedValue();
            place();
        });
        swaying.start();
    }

    private void run(long duration, Consumer<Float> step, @Nullable Runnable then) {
        ValueAnimator running = ValueAnimator.ofFloat(0, duration);
        running.setDuration(duration);
        running.setInterpolator(new LinearInterpolator());
        running.addUpdateListener(a -> {
            step.accept((Float) a.getAnimatedValue());
            place();
        });
        if (then != null) {
            running.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(Animator animation) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (!cancelled) {
                        then.run();
                    }
                }
            });
        }
        animator = running;
        running.start();
    }

    /** How much of a step that starts at {@code start} is done, from 0 to 1. */
    private static float part(float time, long start, long duration) {
        return Math.max(0, Math.min(1, (time - start) / duration));
    }

    /** What is past {@code from}, stretched back to 0 to 1. */
    private static float after(float value, float from) {
        return Math.max(0, (value - from) / (1 - from));
    }

    private void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    /** Everything in its place, without moving. */
    private void settle() {
        for (Node node : nodes) {
            node.across = 1;
            node.down = 1;
            node.scale = 1;
        }
        place();
    }

    /** Puts every bubble at the end of its string. */
    private void place() {
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            View view = node.binding.getRoot();
            float scale = scale(node);
            view.setTranslationX(endX(i) - getWidth() / 2f);
            view.setTranslationY(endY(node) - node.centerY);
            view.setScaleX(scale);
            view.setScaleY(scale);
            view.setVisibility(scale > 0.02f ? VISIBLE : INVISIBLE);
        }
        invalidate();
    }

    // Where things are

    /** The height that shows at once. */
    private float visibleHeight() {
        return getParent() instanceof View ? Math.max(1, ((View) getParent()).getHeight()) : Math.max(1, getHeight());
    }

    /** How big a bubble is: its own growing, and smaller where it comes in or goes out of sight. */
    private float scale(Node node) {
        float atBottom = smooth((visibleHeight() - endY(node) + scrolled) / (bubble * 0.6f));
        return node.scale * Math.min(outOfButton(node), atBottom);
    }

    /** From 0, scrolled up into the button, to 1, well below it. */
    private float outOfButton(Node node) {
        return scrolled > 0 ? smooth((node.centerY - scrolled) / (bubble * 0.6f)) : 1;
    }

    private static float smooth(float value) {
        float at = Math.max(0, Math.min(1, value));
        return at * at * (3 - 2 * at);
    }

    /** On the curve at the height where the bubble is now: at the edges on top, closer further down. */
    private float endX(int index) {
        Node node = nodes.get(index);
        float down = Math.max(0, Math.min(1, (node.centerY - scrolled) / visibleHeight()));
        float outside = getWidth() / 2f - bubble / 2f - Ui.dp(getContext(), SIDE_DP);
        float inside = Math.min(outside, bubble / 2f + Ui.dp(getContext(), MIDDLE_DP));
        float fromMiddle = outside + (inside - outside) * down * down;
        float place = getWidth() / 2f + (index % 2 == 0 ? -fromMiddle : fromMiddle);
        float swing = (float) Math.sin(sway + index * 1.7f) * SWAY_DP * getResources().getDisplayMetrics().density;
        float start = startX(index);
        return start + (place + swing - start) * node.across * outOfButton(node);
    }

    private float endY(Node node) {
        return scrolled + (node.centerY - scrolled) * node.down;
    }

    /** The strings leave the button side by side, evenly: the top row's outside, the lowest inside. */
    private float startX(int index) {
        int count = nodes.size();
        int fromLeft = index % 2 == 0 ? index / 2 : count - 1 - index / 2;
        return getWidth() / 2f + (fromLeft - (count - 1) / 2f) * Ui.dp(getContext(), STRING_GAP_DP);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int size = MeasureSpec.makeMeasureSpec(bubble, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(size, size);
        }
        int rows = (nodes.size() + 1) / 2;
        int height = Ui.dp(getContext(), TOP_DP + BOTTOM_DP) + rows * bubble
                + Math.max(0, rows - 1) * Ui.dp(getContext(), ROW_GAP_DP);
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), resolveSize(height, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        // In the middle; place() moves each one to its spot on the curve
        int x = (right - left - bubble) / 2;
        for (int i = 0; i < nodes.size(); i++) {
            int y = Ui.dp(getContext(), TOP_DP) + (i / 2) * (bubble + Ui.dp(getContext(), ROW_GAP_DP));
            nodes.get(i).centerY = y + bubble / 2f;
            nodes.get(i).binding.getRoot().layout(x, y, x + bubble, y + bubble);
        }
        place();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        // The chosen string goes over the others
        for (int i = 0; i < nodes.size(); i++) {
            if (!isChosen(nodes.get(i))) {
                drawString(canvas, i, false);
            }
        }
        for (int i = 0; i < nodes.size(); i++) {
            if (isChosen(nodes.get(i))) {
                drawString(canvas, i, true);
            }
        }
    }

    private void drawString(Canvas canvas, int index, boolean chosen) {
        Node node = nodes.get(index);
        // Nothing to draw before it drops, or once it is scrolled up into the button
        if (node.down <= 0 || endY(node) <= scrolled) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float startX = startX(index);
        float x = endX(index);
        float y = endY(node);
        string.setColor(chosen ? chosenColor : node.model.isAvailable() ? readyColor : unusableColor);
        string.setStrokeWidth((chosen ? 2.5f : 1.25f) * density);
        path.rewind();
        path.moveTo(startX, scrolled);
        // Straight down first, then out to the side of the bubble
        path.cubicTo(startX, scrolled + (y - scrolled) * 0.7f, startX, y, x, y);
        canvas.drawPath(path, string);
        if (node.scale < 0.2f) {
            dot.setColor(string.getColor());
            canvas.drawCircle(x, y, (chosen ? 5f : 3f) * density, dot);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stop();
        if (swaying != null) {
            swaying.cancel();
            swaying = null;
        }
    }
}
