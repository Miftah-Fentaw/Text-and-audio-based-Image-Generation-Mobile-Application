package media.mint.app.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A group of words in the prompt builder, such as Light or Mood. */
public final class PromptWordGroup {

    /** Examples of what's in the picture, for Mix it up. Not shown as a group. */
    public static final String SUBJECT = "subject";
    /** Joined right after what's in the picture: "a fox in a misty forest" */
    public static final String PLACE = "place";
    /** Joined after a comma */
    public static final String WORDS = "words";

    private final String id;
    private final String name;
    private final String kind;
    private final List<String> words;

    public PromptWordGroup(String id, String name, String kind, List<String> words) {
        this.id = id;
        this.name = name;
        this.kind = SUBJECT.equals(kind) || PLACE.equals(kind) ? kind : WORDS;
        this.words = words != null ? new ArrayList<>(words) : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isSubjects() {
        return SUBJECT.equals(kind);
    }

    public boolean isPlace() {
        return PLACE.equals(kind);
    }

    public List<String> getWords() {
        return Collections.unmodifiableList(words);
    }
}
