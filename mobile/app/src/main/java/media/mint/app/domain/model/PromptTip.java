package media.mint.app.domain.model;

/** One prompt tip, with a prompt that could be better and the better one. */
public final class PromptTip {
    private final String id;
    private final String title;
    private final String body;
    private final String before;
    private final String after;

    public PromptTip(String id, String title, String body, String before, String after) {
        this.id = id;
        this.title = title;
        this.body = body != null ? body : "";
        this.before = before != null ? before : "";
        this.after = after != null ? after : "";
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getBefore() {
        return before;
    }

    public String getAfter() {
        return after;
    }
}
