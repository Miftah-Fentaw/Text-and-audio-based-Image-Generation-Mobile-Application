package media.mint.app.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Columns of pictures that slowly drift up and down, behind the first welcome page and on the
 * sign-in screen. The columns can lean: the wall is then turned and gets extra columns, so the
 * corners stay filled.
 */
public class ArtWallView extends View {

    /** Columns across the view's width. Turning the wall adds more outside it. */
    private static final int COLUMNS = 3;
    /** Height of each tile as a share of its width, repeated down a column. */
    private static final float[] SHAPES = {1.25f, 0.9f, 1.4f, 1f, 1.15f};
    /** Pixels per second, as a share of the column width. Negative moves up. */
    private static final float[] SPEEDS = {-0.16f, 0.12f, -0.2f};

    private final List<Drawable> pictures = new ArrayList<>();
    private final Path clip = new Path();
    private final RectF tile = new RectF();
    private final float gap;
    private final float corner;
    private final long startedAt = SystemClock.uptimeMillis();
    /** Degrees, clockwise: positive leans the tops of the columns to the right. */
    private float tilt;

    public ArtWallView(Context context) {
        this(context, null);
    }

    public ArtWallView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        gap = 10 * density;
        corner = 20 * density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setPictures(@DrawableRes int... ids) {
        pictures.clear();
        for (int id : ids) {
            Drawable picture = ContextCompat.getDrawable(getContext(), id);
            if (picture != null) {
                pictures.add(picture.mutate());
            }
        }
        invalidate();
    }

    /** Leans the columns by this many degrees; positive leans their tops to the right. */
    public void setTilt(float degrees) {
        tilt = degrees;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (pictures.isEmpty() || getWidth() == 0) {
            return;
        }
        int width = getWidth();
        int height = getHeight();
        float columnWidth = (width - gap * (COLUMNS + 1)) / COLUMNS;
        // The area the turned wall has to cover so that no corner shows through
        double angle = Math.toRadians(Math.abs(tilt));
        float areaWidth = (float) (width * Math.cos(angle) + height * Math.sin(angle));
        float areaHeight = (float) (width * Math.sin(angle) + height * Math.cos(angle));
        // Less a hair, so rounding never adds columns to a wall that isn't turned
        int columns = Math.max(COLUMNS, (int) Math.ceil((areaWidth - gap) / (columnWidth + gap) - 0.01));
        if (columns % 2 == 0) {
            // An odd count keeps a column in the middle, as without a tilt
            columns++;
        }
        float start = (width - (columns * (columnWidth + gap) + gap)) / 2;
        float top = (height - areaHeight) / 2;
        float seconds = (SystemClock.uptimeMillis() - startedAt) / 1000f;
        canvas.save();
        canvas.rotate(tilt, width / 2f, height / 2f);
        for (int column = 0; column < columns; column++) {
            drawColumn(canvas, column, columns, start + gap + column * (columnWidth + gap), columnWidth,
                    top, top + areaHeight, seconds);
        }
        canvas.restore();
        postInvalidateOnAnimation();
    }

    /**
     * The three middle columns each have their own pictures, every third one, so neighbours never
     * show the same. Extra columns at the edges of a turned wall repeat the set of the middle
     * column three over, so every picture is seen in the middle.
     */
    private void drawColumn(Canvas canvas, int column, int columns, float left, float width,
                            float areaTop, float areaBottom, float seconds) {
        int set = Math.floorMod(column - (columns - COLUMNS) / 2, COLUMNS);
        int count = (pictures.size() - set + COLUMNS - 1) / COLUMNS;
        if (count <= 0) {
            return;
        }
        // One round of the column's tiles, which then repeats
        float length = 0;
        for (int i = 0; i < count; i++) {
            length += width * shape(column, i) + gap;
        }
        float shift = (seconds * SPEEDS[column % SPEEDS.length] * width) % length;
        if (shift > 0) {
            shift -= length;
        }
        // Columns start at different heights so the rows do not line up
        float top = areaTop + shift - (column % COLUMNS) * width * 0.35f;
        int index = 0;
        while (top < areaBottom) {
            float height = width * shape(column, index % count);
            if (top + height > areaTop) {
                drawTile(canvas, pictures.get(set + (index % count) * COLUMNS), left, top, width, height);
            }
            top += height + gap;
            index++;
        }
    }

    private static float shape(int column, int index) {
        return SHAPES[(index + column * 2) % SHAPES.length];
    }

    /** Fills the tile and crops what is left over, like centerCrop. */
    private void drawTile(Canvas canvas, Drawable picture, float left, float top, float width, float height) {
        tile.set(left, top, left + width, top + height);
        clip.reset();
        clip.addRoundRect(tile, corner, corner, Path.Direction.CW);
        int pictureWidth = Math.max(1, picture.getIntrinsicWidth());
        int pictureHeight = Math.max(1, picture.getIntrinsicHeight());
        float scale = Math.max(width / pictureWidth, height / pictureHeight);
        float drawnWidth = pictureWidth * scale;
        float drawnHeight = pictureHeight * scale;
        int x = Math.round(left + (width - drawnWidth) / 2);
        int y = Math.round(top + (height - drawnHeight) / 2);
        picture.setBounds(x, y, x + Math.round(drawnWidth), y + Math.round(drawnHeight));
        canvas.save();
        canvas.clipPath(clip);
        picture.draw(canvas);
        canvas.restore();
    }
}
