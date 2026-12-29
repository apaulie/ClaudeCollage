package app.learning.progress;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.Lesson;
import app.learning.progress.CompletionRepository.Done;
import app.learning.progress.CompletionRepository.ItemType;

@Service
public class ProgressService {

    private final Curriculum curriculum;
    private final CompletionRepository completions;

    public ProgressService(Curriculum curriculum, CompletionRepository completions) {
        this.curriculum = curriculum;
        this.completions = completions;
    }

    @Transactional(readOnly = true)
    public List<CourseProgress> all() {
        Map<String, Done> doneByCourse = completions.findAll();

        return curriculum.courses().stream()
                .map(course -> progressOf(course, doneByCourse))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, CourseProgress> byId() {
        return all().stream()
                .collect(Collectors.toMap(progress -> progress.course().id(), Function.identity()));
    }

    @Transactional(readOnly = true)
    public CourseProgress of(Course course) {
        Done done = completions.find(course.id());
        return new CourseProgress(course, done.lessons(), done.project());
    }

    @Transactional
    public CourseProgress toggleLesson(Course course, int index) {
        if (!course.hasLesson(index)) {
            throw new IllegalArgumentException("Course " + course.id() + " has no lesson " + index);
        }

        completions.toggle(course.id(), ItemType.LESSON, index);
        return of(course);
    }

    /** Marks a lesson done, leaving it done if it already was. Used when a quiz is passed. */
    @Transactional
    public CourseProgress markLessonDone(Course course, int index) {
        if (!course.hasLesson(index)) {
            throw new IllegalArgumentException("Course " + course.id() + " has no lesson " + index);
        }

        completions.markDone(course.id(), ItemType.LESSON, index);
        return of(course);
    }

    @Transactional
    public CourseProgress toggleProject(Course course) {
        if (!course.hasProject()) {
            throw new IllegalArgumentException("Course " + course.id() + " has no project");
        }

        // The project is stored as item 0, since a course has at most one.
        completions.toggle(course.id(), ItemType.PROJECT, 0);
        return of(course);
    }

    /**
     * Picks the next thing to study in the core path: carry on with a course already
     * started, otherwise start the first course whose prerequisites are all done. A course
     * that's only started through credit for earlier work waits until its prerequisites are
     * done, so the plan's order holds.
     */
    @Transactional(readOnly = true)
    public Optional<NextStep> nextStep() {
        Map<String, CourseProgress> progressById = byId();

        List<CourseProgress> coreProgress = curriculum.coreCourses().stream()
                .map(course -> progressById.get(course.id()))
                .toList();

        Optional<CourseProgress> started = coreProgress.stream()
                .filter(progress -> progress.status() == CourseStatus.IN_PROGRESS)
                .filter(progress -> allPrerequisitesDone(progress.course(), progressById))
                .findFirst();

        Optional<CourseProgress> chosen = started.or(() -> firstReadyToStart(coreProgress, progressById));

        return chosen.map(progress -> new NextStep(progress, progress.nextLesson()));
    }

    /** The first course not started yet whose prerequisites are all done. */
    private static Optional<CourseProgress> firstReadyToStart(
            List<CourseProgress> coreProgress, Map<String, CourseProgress> progressById) {
        return coreProgress.stream()
                .filter(progress -> progress.status() == CourseStatus.NOT_STARTED)
                .filter(progress -> allPrerequisitesDone(progress.course(), progressById))
                .findFirst();
    }

    private static boolean allPrerequisitesDone(Course course, Map<String, CourseProgress> progressById) {
        return course.prerequisites().stream()
                .allMatch(prerequisiteId -> progressById.get(prerequisiteId).status() == CourseStatus.DONE);
    }

    private static CourseProgress progressOf(Course course, Map<String, Done> doneByCourse) {
        Done done = doneByCourse.getOrDefault(course.id(), Done.NOTHING);
        return new CourseProgress(course, done.lessons(), done.project());
    }

    /**
     * What to study next: a lesson, or the course project when every lesson is done.
     * {@code lesson} is null in the project case; the Today page checks {@link #isProject()}.
     */
    public record NextStep(CourseProgress progress, Lesson lesson) {
        public boolean isProject() {
            return lesson == null;
        }
    }
}
