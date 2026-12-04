package com.project.imagegeneration.presentation.view;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.domain.model.ImageStyle;

/** Lets fragments move around the app without knowing about the activity. */
public interface Navigator {

    enum Tab { HOME, EXPLORE, CREATE, GALLERY, PROFILE }

    void selectTab(Tab tab);

    /** Opens the create tab to type a prompt. Null keeps the prompt or style that is already there. */
    void openTyping(@Nullable String prompt, @Nullable ImageStyle style);

    /** Opens the create tab to say a prompt out loud. */
    void openSpeaking();

    /** Opens a screen on top of the current tab. */
    void open(Fragment screen);

    void openMenu();

    void confirmSignOut();

    static Navigator from(Fragment fragment) {
        return (Navigator) fragment.requireActivity();
    }
}
