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
    private final Map<String, Course> coursesById;

    public Curriculum(int hoursPerWeek, List<Stage> stages, List<Course> courses) {
        this.hoursPerWeek = hoursPerWeek;

        this.stages =
                stages.stream().sorted(Comparator.comparingInt(Stage::number)).toList();

        Comparator<Course> coreFirstThenByNumber =
                Comparator.comparing(Course::optional).thenComparing(Curriculum::numberForSorting);
        this.courses = courses.stream().sorted(coreFirstThenByNumber).toList();

        this.coursesById = this.courses.stream().collect(Collectors.toMap(Course::id, Function.identity()));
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
        return courses.stream().filter(course -> !course.optional()).toList();
    }

    public List<Course> optionalCourses() {
        return courses.stream().filter(Course::optional).toList();
    }

    public List<Course> coursesInStage(int stage) {
        return coreCourses().stream().filter(course -> course.stage() == stage).toList();
    }

    public Optional<Course> course(String id) {
        return Optional.ofNullable(coursesById.get(id));
    }

    /** The course's label, or an empty string when the id is null or unknown. */
    public String courseLabel(String id) {
        if (id == null) {
            return "";
        }

        return course(id).map(Course::label).orElse("");
    }

    public Optional<Stage> stage(int number) {
        return stages.stream().filter(stage -> stage.number() == number).findFirst();
    }

    public int coreWeeks() {
        return coreCourses().stream().mapToInt(Course::weeks).sum();
    }

    public int stageWeeks(int stage) {
        return coursesInStage(stage).stream().mapToInt(Course::weeks).sum();
    }

    /** Optional courses have no number; they sort after every numbered course. */
    private static int numberForSorting(Course course) {
        if (course.number() == null) {
            return Integer.MAX_VALUE;
        }

        return course.number();
    }
}
