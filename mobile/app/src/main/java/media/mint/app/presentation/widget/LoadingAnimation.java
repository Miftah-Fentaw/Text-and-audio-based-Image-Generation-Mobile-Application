package media.mint.app.presentation.widget;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieDrawable;
import com.airbnb.lottie.LottieProperty;
import com.airbnb.lottie.model.KeyPath;

import media.mint.app.R;

/**
 * The Mint loading animation (res/raw/loading.json), playing on a loop in the theme's colours.
 * {@link LoadingOverlay} shows it over a screen; small places, like a list that is loading more,
 * use it on its own.
 */
public class LoadingAnimation extends LottieAnimationView {

    public LoadingAnimation(@NonNull Context context) {
        this(context, null);
    }

    public LoadingAnimation(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setAnimation(R.raw.loading);
        setRepeatCount(LottieDrawable.INFINITE);
        int ink = ContextCompat.getColor(context, R.color.text_primary);
        int brand = ContextCompat.getColor(context, R.color.brand);
        // The file has dark navy squares and lime ones: ink (black or white) and the brand lime
        addValueCallback(new KeyPath("**"), LottieProperty.COLOR,
                frame -> Color.red(frame.getStartValue()) < 0x80 ? ink : brand);
        if (!isInEditMode()) {
            playAnimation();
        }
    }
}
