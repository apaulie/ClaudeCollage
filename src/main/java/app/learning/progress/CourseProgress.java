package app.learning.progress;

import java.util.Set;

import app.learning.curriculum.Course;
import app.learning.curriculum.Lesson;

/** How far along one course is. */
public record CourseProgress(Course course, Set<Integer> doneLessons, boolean projectDone) {

    public CourseProgress {
        doneLessons = Set.copyOf(doneLessons);
    }

    public boolean isLessonDone(int index) {
        return doneLessons.contains(index);
    }

    public int total() {
        return course.lessons().size() + (course.hasProject() ? 1 : 0);
    }

    public int done() {
        int lessons = (int) course.lessons().stream()
                .filter(l -> doneLessons.contains(l.index()))
                .count();
        return lessons + (course.hasProject() && projectDone ? 1 : 0);
    }

    public int percent() {
        return total() == 0 ? 0 : (int) Math.floor(100.0 * done() / total());
    }

    public CourseStatus status() {
        int done = done();
        if (done == 0) {
            return CourseStatus.NOT_STARTED;
        }
        return done >= total() ? CourseStatus.DONE : CourseStatus.IN_PROGRESS;
    }

    /** The first lesson not yet done, or null when all lessons are done. */
    public Lesson nextLesson() {
        return course.lessons().stream()
                .filter(l -> !doneLessons.contains(l.index()))
                .findFirst()
                .orElse(null);
    }
}
