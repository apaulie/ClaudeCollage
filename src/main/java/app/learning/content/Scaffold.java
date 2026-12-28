package app.learning.content;

import java.util.List;

/**
 * A folder layout and the steps that make it, already filled in for one project
 * ({@code {{folder}}} and {@code {{package}}} replaced). {@code folders} are the empty
 * directories the launcher script makes, relative to the project folder.
 */
public record Scaffold(String name, String title, String tree, List<String> folders, List<ScaffoldStep> steps) {

    public Scaffold {
        folders = List.copyOf(folders);
        steps = List.copyOf(steps);
    }
}
