package app.learning.content;

import java.util.List;

/**
 * A course project as described in its {@code project.yaml}.
 *
 * @param courseId   the course it belongs to
 * @param title      a short name for the project
 * @param summary    what gets built and why
 * @param language   the main language or format, such as "Java" or "Markdown + LaTeX"
 * @param scaffold   which scaffold sets up its folder
 * @param folder     the project folder's name, under {@code ~/projects}
 * @param goals      what the finished project shows
 * @param milestones the order to build it in
 * @param outOfScope what the project guide steers away from
 */
public record ProjectBrief(
        String courseId,
        String title,
        String summary,
        String language,
        Scaffold scaffold,
        String folder,
        List<String> goals,
        List<Milestone> milestones,
        List<String> outOfScope) {

    public ProjectBrief {
        goals = List.copyOf(goals);
        milestones = List.copyOf(milestones);
        outOfScope = List.copyOf(outOfScope);
    }

    /** The folder's full path as typed in a terminal. */
    public String folderPath() {
        return "~/projects/" + folder;
    }
}
