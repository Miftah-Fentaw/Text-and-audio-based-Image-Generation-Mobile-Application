package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.widget.TextViewCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.RelativeCornerSize;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.User;

/** A round avatar in a brand ring: the Google profile picture, or the initials until there is one. */
public class AvatarView extends FrameLayout {

    private final AppCompatTextView initials;
    private final ShapeableImageView photo;

    public AvatarView(Context context) {
        this(context, null);
    }

    public AvatarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setBackgroundResource(R.drawable.bg_avatar);

        initials = new AppCompatTextView(context);
        TextViewCompat.setTextAppearance(initials, R.style.Text_MediaHub_AvatarText);
        initials.setGravity(Gravity.CENTER);
        initials.setMaxLines(1);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(initials, 8, 44, 1, TypedValue.COMPLEX_UNIT_SP);
        initials.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(initials, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        photo = new ShapeableImageView(context);
        photo.setShapeAppearanceModel(ShapeAppearanceModel.builder()
                .setAllCornerSizes(new RelativeCornerSize(0.5f)).build());
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        photo.setVisibility(GONE);
        addView(photo, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // The letters fill the middle of the circle at any size
        int inset = Math.round(Math.min(w, h) * 0.24f);
        initials.setPadding(inset, inset, inset, inset);
        // The ring around a photo: 4.5dp on a 48dp avatar, thinner on small ones
        int ring = Math.round(Math.min(w, h) * 0.094f);
        LayoutParams params = (LayoutParams) photo.getLayoutParams();
        if (params.leftMargin != ring) {
            params.setMargins(ring, ring, ring, ring);
            post(() -> photo.setLayoutParams(params));
        }
    }

    public void setUser(@Nullable User user) {
        setInitials(user != null ? user.getInitials() : "");
        String url = user != null ? user.getPhotoUrl() : null;
        if (url == null || url.isEmpty()) {
            Glide.with(this).clear(photo);
            photo.setVisibility(GONE);
        } else {
            photo.setVisibility(VISIBLE);
            Glide.with(this).load(url).into(photo);
        }
    }

    public void setInitials(String text) {
        initials.setText(text);
    }
}
