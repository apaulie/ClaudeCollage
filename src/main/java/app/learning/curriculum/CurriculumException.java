package app.learning.curriculum;

import java.util.List;

/** Thrown at startup when the curriculum file has mistakes; lists all of them at once. */
public class CurriculumException extends RuntimeException {

    private final List<String> problems;

    public CurriculumException(String source, List<String> problems) {
        super("The curriculum in " + source + " has " + problems.size() + " problem(s):\n - "
                + String.join("\n - ", problems));
        this.problems = List.copyOf(problems);
    }

    public CurriculumException(String source, Throwable cause) {
        super("Could not read the curriculum in " + source + ": " + cause.getMessage(), cause);
        this.problems = List.of(cause.getMessage());
    }

    public List<String> problems() {
        return problems;
    }
}
