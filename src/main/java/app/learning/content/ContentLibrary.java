package app.learning.content;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The readings, quizzes and project briefs, loaded and checked by {@link ContentLoader}.
 * Read-only, like {@code Curriculum}: other features use it directly.
 */
public final class ContentLibrary {

    private final Map<String, Map<Integer, LessonContent>> lessonsByCourse;
    private final Map<String, ProjectBrief> projectsByCourse;

    public ContentLibrary(
            Map<String, Map<Integer, LessonContent>> lessonsByCourse, Map<String, ProjectBrief> projectsByCourse) {
        this.lessonsByCourse = Map.copyOf(lessonsByCourse);
        this.projectsByCourse = Map.copyOf(projectsByCourse);
    }

    public Optional<LessonContent> lesson(String courseId, int lessonIndex) {
        Map<Integer, LessonContent> courseLessons = lessonsByCourse.getOrDefault(courseId, Map.of());
        return Optional.ofNullable(courseLessons.get(lessonIndex));
    }

    public boolean hasReading(String courseId, int lessonIndex) {
        return lesson(courseId, lessonIndex).isPresent();
    }

    /** How many of the course's lessons have a reading written. */
    public int readingCount(String courseId) {
        return lessonsByCourse.getOrDefault(courseId, Map.of()).size();
    }

    public Optional<ProjectBrief> project(String courseId) {
        return Optional.ofNullable(projectsByCourse.get(courseId));
    }

    /** Course ids that have at least one reading, for the README and tests. */
    public List<String> coursesWithReadings() {
        return lessonsByCourse.keySet().stream().sorted().toList();
    }
}
