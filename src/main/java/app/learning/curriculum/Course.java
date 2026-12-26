package app.learning.curriculum;

import java.util.List;

/**
 * A course from the curriculum file. Core courses have a number and a stage;
 * optional courses have neither.
 */
public record Course(
        String id,
        Integer number,
        Integer stage,
        String title,
        String materials,
        int weeks,
        String project,
        List<String> prerequisites,
        boolean optional,
        List<Lesson> lessons) {

    public boolean hasProject() {
        return project != null && !project.isBlank();
    }

    /** "3. Data structures and algorithms", or just the title for optional courses. */
    public String label() {
        return number == null ? title : number + ". " + title;
    }

    public Lesson lesson(int index) {
        if (index < 1 || index > lessons.size()) {
            return null;
        }
        return lessons.get(index - 1);
    }
}
