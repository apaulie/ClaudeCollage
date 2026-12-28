package app.learning.content;

import java.util.List;

/** Thrown at startup when lesson or project files have mistakes; lists all of them at once. */
public class ContentException extends RuntimeException {

    private final List<String> problems;

    public ContentException(List<String> problems) {
        super("The lesson and project files have " + problems.size() + " problem(s):\n - "
                + String.join("\n - ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
