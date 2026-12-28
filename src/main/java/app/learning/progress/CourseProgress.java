package app.learning.progress;

import java.util.HashSet;
import java.util.Set;

import app.learning.curriculum.Course;
import app.learning.curriculum.Lesson;

/**
 * How far along one course is. Lessons and the project credited from earlier work (see
 * {@code Credit}) count as done, on top of what was ticked or passed in the app.
 */
public record CourseProgress(Course course, Set<Integer> doneLessons, boolean projectDone) {

    public CourseProgress {
        Set<Integer> doneOrCredited = new HashSet<>(doneLessons);
        for (Lesson lesson : course.lessons()) {
            if (course.credit().coversLesson(lesson.index())) {
                doneOrCredited.add(lesson.index());
            }
        }

        doneLessons = Set.copyOf(doneOrCredited);
        projectDone = projectDone || course.credit().coversProject();
    }

    public boolean isLessonDone(int index) {
        return doneLessons.contains(index);
    }

    /** Number of things to do in the course: every lesson, plus the project if there is one. */
    public int total() {
        int lessonCount = course.lessons().size();
        if (course.hasProject()) {
            return lessonCount + 1;
        }

        return lessonCount;
    }

    /** Number of things done: lessons ticked off, plus the project if it is done. */
    public int done() {
        int doneLessonCount = (int) course.lessons().stream()
                .filter(lesson -> doneLessons.contains(lesson.index()))
                .count();

        if (course.hasProject() && projectDone) {
            return doneLessonCount + 1;
        }

        return doneLessonCount;
    }

    /** Percent done, rounded down so a course only shows 100 when everything is done. */
    public int percent() {
        int total = total();
        if (total == 0) {
            return 0;
        }

        return (int) Math.floor(100.0 * done() / total);
    }

    public CourseStatus status() {
        int done = done();
        if (done == 0) {
            return CourseStatus.NOT_STARTED;
        }

        if (done >= total()) {
            return CourseStatus.DONE;
        }

        return CourseStatus.IN_PROGRESS;
    }

    /**
     * The first lesson not yet done, or null when all lessons are done (the project is next).
     * The Today page reads the null as "show the project".
     */
    public Lesson nextLesson() {
        return course.lessons().stream()
                .filter(lesson -> !doneLessons.contains(lesson.index()))
                .findFirst()
                .orElse(null);
    }
}
