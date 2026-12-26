package app.learning.progress;

public enum CourseStatus {
    NOT_STARTED("Not started"),
    IN_PROGRESS("In progress"),
    DONE("Done");

    private final String label;

    CourseStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Used as a CSS class and in the map data: "not-started", "in-progress", "done". */
    public String css() {
        return name().toLowerCase().replace('_', '-');
    }
}
