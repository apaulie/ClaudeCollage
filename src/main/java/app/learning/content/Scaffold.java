package app.learning.content;

import java.util.List;

/**
 * A folder layout and the steps that make it, already filled in for one project
 * ({@code {{folder}}} and {@code {{package}}} replaced).
 */
public record Scaffold(String name, String title, String tree, List<ScaffoldStep> steps) {

    public Scaffold {
        steps = List.copyOf(steps);
    }
}
