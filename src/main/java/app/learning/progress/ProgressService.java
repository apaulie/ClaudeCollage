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

    /** What to study next: a lesson, or the course project when every lesson is done. */
    public record NextStep(CourseProgress progress, Lesson lesson) {
        public boolean isProject() {
            return lesson == null;
        }
    }

    private final Curriculum curriculum;
    private final CompletionRepository completions;

    public ProgressService(Curriculum curriculum, CompletionRepository completions) {
        this.curriculum = curriculum;
        this.completions = completions;
    }

    @Transactional(readOnly = true)
    public List<CourseProgress> all() {
        Map<String, Done> done = completions.findAll();
        return curriculum.courses().stream().map(c -> of(c, done)).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, CourseProgress> byId() {
        return all().stream().collect(Collectors.toMap(p -> p.course().id(), Function.identity()));
    }

    @Transactional(readOnly = true)
    public CourseProgress of(Course course) {
        Done done = completions.find(course.id());
        return new CourseProgress(course, done.lessons(), done.project());
    }

    @Transactional
    public CourseProgress toggleLesson(Course course, int index) {
        if (course.lesson(index) == null) {
            throw new IllegalArgumentException("Course " + course.id() + " has no lesson " + index);
        }
        completions.toggle(course.id(), ItemType.LESSON, index);
        return of(course);
    }

    @Transactional
    public CourseProgress toggleProject(Course course) {
        if (!course.hasProject()) {
            throw new IllegalArgumentException("Course " + course.id() + " has no project");
        }
        completions.toggle(course.id(), ItemType.PROJECT, 0);
        return of(course);
    }

    /**
     * Picks the next thing to study in the core path: carry on with a course already
     * started, otherwise start the first course whose prerequisites are all done.
     */
    @Transactional(readOnly = true)
    public Optional<NextStep> nextStep() {
        Map<String, CourseProgress> progress = byId();
        List<CourseProgress> core =
                curriculum.coreCourses().stream().map(c -> progress.get(c.id())).toList();
        Optional<CourseProgress> pick = core.stream()
                .filter(p -> p.status() == CourseStatus.IN_PROGRESS)
                .findFirst()
                .or(() -> core.stream()
                        .filter(p -> p.status() == CourseStatus.NOT_STARTED)
                        .filter(p -> p.course().prerequisites().stream()
                                .allMatch(pre -> progress.get(pre).status() == CourseStatus.DONE))
                        .findFirst());
        return pick.map(p -> new NextStep(p, p.nextLesson()));
    }

    static CourseProgress of(Course course, Map<String, Done> done) {
        Done d = done.getOrDefault(course.id(), Done.NOTHING);
        return new CourseProgress(course, d.lessons(), d.project());
    }
}
