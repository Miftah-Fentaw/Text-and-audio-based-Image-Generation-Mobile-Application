package media.mint.app.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything the app shows that comes from the server's content tables. */
public final class AppContent {

    private static final AppContent EMPTY = new AppContent(Collections.emptyList(), Collections.emptyList(),
            Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

    private final List<Theme> themes;
    private final List<ImageStyle> styles;
    private final List<Idea> ideas;
    private final List<PromptTip> tips;
    private final List<PromptWordGroup> promptWords;

    public AppContent(List<Theme> themes, List<ImageStyle> styles, List<Idea> ideas, List<PromptTip> tips,
                      List<PromptWordGroup> promptWords) {
        this.themes = Collections.unmodifiableList(new ArrayList<>(themes));
        this.styles = Collections.unmodifiableList(new ArrayList<>(styles));
        this.ideas = Collections.unmodifiableList(new ArrayList<>(ideas));
        this.tips = Collections.unmodifiableList(new ArrayList<>(tips));
        this.promptWords = Collections.unmodifiableList(new ArrayList<>(promptWords));
    }

    /** Before anything was loaded */
    public static AppContent empty() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return ideas.isEmpty() && styles.isEmpty() && tips.isEmpty();
    }

    public List<Theme> getThemes() {
        return themes;
    }

    public List<ImageStyle> getStyles() {
        return styles;
    }

    public List<Idea> getIdeas() {
        return ideas;
    }

    public List<PromptTip> getTips() {
        return tips;
    }

    /** The prompt builder's groups, in the order their words are joined */
    public List<PromptWordGroup> getPromptWords() {
        return promptWords;
    }

    @Nullable
    public Idea findIdea(@Nullable String id) {
        for (Idea idea : ideas) {
            if (idea.getId().equals(id)) {
                return idea;
            }
        }
        return null;
    }

    @Nullable
    public Theme findTheme(@Nullable String id) {
        for (Theme theme : themes) {
            if (theme.getId().equals(id)) {
                return theme;
            }
        }
        return null;
    }
}
