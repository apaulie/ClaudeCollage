package app.learning.curriculum;

import java.util.Map;

/**
 * What in a course is already done from earlier work, with the evidence for each item.
 * A credited lesson or project counts as done; its quiz stays open as a check.
 *
 * @param everything    a note when the whole course is credited, or an empty string
 * @param project       a note when the project is credited, or an empty string
 * @param projectSoFar  for a project only partly done, what's done already, or an empty string
 * @param lessons       notes for credited lessons, by lesson number
 */
public record Credit(String everything, String project, String projectSoFar, Map<Integer, String> lessons) {

    public static final Credit NONE = new Credit("", "", "", Map.of());

    public Credit {
        lessons = Map.copyOf(lessons);
    }

    public boolean coversEverything() {
        return !everything.isBlank();
    }

    public boolean coversProject() {
        return coversEverything() || !project.isBlank();
    }

    public boolean coversLesson(int index) {
        return coversEverything() || lessons.containsKey(index);
    }

    public boolean hasProjectSoFar() {
        return !projectSoFar.isBlank();
    }

    /** The evidence for the project's credit. */
    public String projectNote() {
        if (!project.isBlank()) {
            return project;
        }

        return everything;
    }

    /** The evidence for a lesson's credit, or an empty string when it isn't credited. */
    public String lessonNote(int index) {
        if (lessons.containsKey(index)) {
            return lessons.get(index);
        }

        if (coversEverything()) {
            return everything;
        }

        return "";
    }

    public boolean isEmpty() {
        return !coversEverything() && project.isBlank() && projectSoFar.isBlank() && lessons.isEmpty();
    }
}
