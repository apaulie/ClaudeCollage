package app.learning.curriculum;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The whole plan: stages and courses, already checked by {@link CurriculumLoader}. */
public final class Curriculum {

    private final int hoursPerWeek;
    private final List<Stage> stages;
    private final List<Course> courses;
    private final Map<String, Course> byId;

    public Curriculum(int hoursPerWeek, List<Stage> stages, List<Course> courses) {
        this.hoursPerWeek = hoursPerWeek;
        this.stages =
                stages.stream().sorted(Comparator.comparingInt(Stage::number)).toList();
        this.courses = courses.stream()
                .sorted(Comparator.comparing((Course c) -> c.optional())
                        .thenComparing(c -> c.number() == null ? Integer.MAX_VALUE : c.number()))
                .toList();
        this.byId = this.courses.stream().collect(Collectors.toMap(Course::id, Function.identity()));
    }

    public int hoursPerWeek() {
        return hoursPerWeek;
    }

    public List<Stage> stages() {
        return stages;
    }

    /** All courses: core courses in number order, then the optional ones. */
    public List<Course> courses() {
        return courses;
    }

    public List<Course> coreCourses() {
        return courses.stream().filter(c -> !c.optional()).toList();
    }

    public List<Course> optionalCourses() {
        return courses.stream().filter(Course::optional).toList();
    }

    public List<Course> coursesInStage(int stage) {
        return coreCourses().stream().filter(c -> c.stage() == stage).toList();
    }

    public Optional<Course> course(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    /** The course's label, or an empty string when the id is null or unknown. */
    public String courseLabel(String id) {
        Course c = id == null ? null : byId.get(id);
        return c == null ? "" : c.label();
    }

    public Optional<Stage> stage(int number) {
        return stages.stream().filter(s -> s.number() == number).findFirst();
    }

    public int coreWeeks() {
        return coreCourses().stream().mapToInt(Course::weeks).sum();
    }

    public int stageWeeks(int stage) {
        return coursesInStage(stage).stream().mapToInt(Course::weeks).sum();
    }
}
