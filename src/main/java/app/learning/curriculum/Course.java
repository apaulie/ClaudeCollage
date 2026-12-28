package app.learning.curriculum;

import java.util.List;

/**
 * A course from the curriculum file.
 *
 * <p>Core courses have a number and a stage. Optional courses have neither, so {@code number}
 * and {@code stage} are null for them; {@code project} is null when the course has no project.
 * {@code credit} says what is already done from earlier work ({@link Credit#NONE} when nothing is).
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
        List<Lesson> lessons,
        Credit credit) {

    public boolean hasProject() {
        return project != null && !project.isBlank();
    }

    /** "3. Data structures and algorithms", or just the title for optional courses. */
    public String label() {
        if (number == null) {
            return title;
        }

        return number + ". " + title;
    }

    /** True when the course has a lesson with this index (lessons count from 1). */
    public boolean hasLesson(int index) {
        return index >= 1 && index <= lessons.size();
    }

    /**
     * The lesson with this index, counting from 1, or null when there is none.
     * The templates take the result as it is, which is why this isn't an Optional;
     * Java code checks {@link #hasLesson(int)} first.
     */
    public Lesson lesson(int index) {
        if (!hasLesson(index)) {
            return null;
        }

        return lessons.get(index - 1);
    }
}
