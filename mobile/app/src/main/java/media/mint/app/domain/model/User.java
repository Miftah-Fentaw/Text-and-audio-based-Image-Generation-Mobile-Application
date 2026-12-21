package media.mint.app.domain.model;

import androidx.annotation.Nullable;

import java.util.Locale;

public class User {

    private final String id;
    private final String name;
    private final String email;
    /** The Google profile picture, when the account has one */
    @Nullable
    private final String photoUrl;
    /** Whether new images are shared in Explore unless the user says otherwise */
    private final boolean defaultPublic;

    public User(String id, String name, String email) {
        this(id, name, email, null);
    }

    public User(String id, String name, String email, @Nullable String photoUrl) {
        this(id, name, email, photoUrl, false);
    }

    public User(String id, String name, String email, @Nullable String photoUrl, boolean defaultPublic) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.photoUrl = photoUrl;
        this.defaultPublic = defaultPublic;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    @Nullable
    public String getPhotoUrl() {
        return photoUrl;
    }

    public boolean isDefaultPublic() {
        return defaultPublic;
    }

    /** The first name, for greetings. */
    public String getFirstName() {
        String[] words = name.trim().split("\\s+");
        return words[0];
    }

    /** One or two letters for the avatar. */
    public String getInitials() {
        String[] words = name.trim().split("\\s+");
        String first = firstLetter(words[0]);
        return words.length > 1 ? first + firstLetter(words[words.length - 1]) : first;
    }

    private static String firstLetter(String word) {
        return word.isEmpty() ? "" : new String(Character.toChars(word.codePointAt(0))).toUpperCase(Locale.ROOT);
    }
}
