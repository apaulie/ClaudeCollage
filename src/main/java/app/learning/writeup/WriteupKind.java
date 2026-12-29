package app.learning.writeup;

import java.util.Optional;

/** The three write-ups each project gets. */
public enum WriteupKind {
    README("readme", "README write-up", "Turns into the README.md for the project's repo."),
    REVIEW("review", "Post-project review", "Just for you: what went well, where you got stuck, what's next."),
    PORTFOLIO("portfolio", "Portfolio blurb", "Turns into the Home card and Projects entry on samsonhq.net.");

    private final String slug;
    private final String title;
    private final String purpose;

    WriteupKind(String slug, String title, String purpose) {
        this.slug = slug;
        this.title = title;
        this.purpose = purpose;
    }

    public static Optional<WriteupKind> fromSlug(String slug) {
        for (WriteupKind kind : values()) {
            if (kind.slug.equals(slug)) {
                return Optional.of(kind);
            }
        }

        return Optional.empty();
    }

    public String slug() {
        return slug;
    }

    public String title() {
        return title;
    }

    public String purpose() {
        return purpose;
    }
}
