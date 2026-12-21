package media.mint.app.domain.model;

/** What an idea is about, such as Nature or Food, from the server's themes table. */
public final class Theme {
    private final String id;
    private final String name;
    private final String description;

    public Theme(String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description != null ? description : "";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
