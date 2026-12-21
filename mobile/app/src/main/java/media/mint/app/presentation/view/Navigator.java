package media.mint.app.presentation.view;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.ImageStyle;

/** Lets fragments move around the app without knowing about the activity. */
public interface Navigator {

    enum Tab { HOME, EXPLORE, CREATE, GALLERY, TOOLS }

    void selectTab(Tab tab);

    /**
     * Opens the create tab to type a prompt. Null keeps the prompt or style that is already there.
     * Without a prompt the keyboard opens.
     */
    void openTyping(@Nullable String prompt, @Nullable ImageStyle style);

    /** Opens the create tab with an idea's prompt, style and shape. */
    void openIdea(Idea idea);

    /** Opens the create tab and starts listening. */
    void openSpeaking();

    /** Opens a screen on top of the current tab. */
    void open(Fragment screen);

    /** Shows one image from the gallery. */
    void openCreation(String creationId);

    /** Shows one image, growing it out of the card that was tapped. */
    void openCreation(String creationId, View from);

    /** Slides in the side menu. */
    void openDrawer();

    void confirmSignOut();

    /** Leaves for the log in screen, after the account was deleted or the session ended. */
    void leave(boolean sessionEnded);

    static Navigator from(Fragment fragment) {
        return (Navigator) fragment.requireActivity();
    }
}
