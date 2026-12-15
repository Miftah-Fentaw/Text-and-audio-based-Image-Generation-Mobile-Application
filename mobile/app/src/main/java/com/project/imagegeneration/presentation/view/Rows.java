package com.project.imagegeneration.presentation.view;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ViewSettingRowBinding;

/** Fills in the rows of the profile and settings cards. */
public final class Rows {

    private Rows() {
    }

    /** A row that opens something. The value, if any, is shown under the name. */
    public static void link(ViewSettingRowBinding row, @DrawableRes int icon, @StringRes int title,
                            @Nullable CharSequence value, Runnable onClick) {
        row.rowIcon.setImageResource(icon);
        row.rowTitle.setText(title);
        setValue(row, value);
        Ui.show(row.rowChevron, true);
        Ui.show(row.rowSwitch, false);
        row.row.setOnClickListener(v -> onClick.run());
    }

    public static void setValue(ViewSettingRowBinding row, @Nullable CharSequence value) {
        row.rowValue.setText(value);
        Ui.show(row.rowValue, value != null && value.length() > 0);
    }

    /** A row with a switch. The whole row flips it. */
    public static void toggle(ViewSettingRowBinding row, @DrawableRes int icon, @StringRes int title,
                              @Nullable CharSequence summary, boolean checked, Consumer<Boolean> onChange) {
        row.rowIcon.setImageResource(icon);
        row.rowTitle.setText(title);
        setValue(row, summary);
        Ui.show(row.rowChevron, false);
        Ui.show(row.rowSwitch, true);
        setChecked(row, checked);
        row.row.setOnClickListener(v -> {
            boolean now = !row.rowSwitch.isChecked();
            setChecked(row, now);
            onChange.accept(now);
        });
    }

    public static void setChecked(ViewSettingRowBinding row, boolean checked) {
        row.rowSwitch.setChecked(checked);
        ViewCompat.setStateDescription(row.row, row.row.getContext().getString(checked ? R.string.on : R.string.off));
    }
}
