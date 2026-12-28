package app.learning.curriculum;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * Reads the curriculum YAML and checks it: unique ids, known stages,
 * prerequisites that exist, point backwards in the plan and form no cycle.
 */
public final class CurriculumLoader {

    private static final Pattern ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    private static final int DEFAULT_HOURS_PER_WEEK = 6;

    private final YAMLMapper mapper = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public Curriculum load(InputStream in, String source) {
        RawFile raw = read(in, source);

        // YAML leaves a missing list as null; treat it as empty.
        List<Stage> stages = listOrEmpty(raw.stages());
        List<RawCourse> rawCourses = listOrEmpty(raw.courses());

        List<String> problems = new ArrayList<>();
        Set<Integer> stageNumbers = checkStages(stages, problems);
        Map<String, RawCourse> coursesById = checkCourses(rawCourses, stageNumbers, problems);
        checkPrerequisites(coursesById, problems);

        if (problems.isEmpty()) {
            findCycle(coursesById).ifPresent(cycle -> problems.add("prerequisites form a loop: " + cycle));
        }

        if (!problems.isEmpty()) {
            throw new CurriculumException(source, problems);
        }

        List<Course> courses =
                rawCourses.stream().map(CurriculumLoader::toCourse).toList();

        int hoursPerWeek = DEFAULT_HOURS_PER_WEEK;
        if (raw.hoursPerWeek() != null) {
            hoursPerWeek = raw.hoursPerWeek();
        }

        return new Curriculum(hoursPerWeek, stages, courses);
    }

    private RawFile read(InputStream in, String source) {
        RawFile raw;
        try (in) {
            raw = mapper.readValue(in, RawFile.class);
        } catch (JacksonException | IOException readError) {
            throw new CurriculumException(source, readError);
        }

        // Jackson returns null for an empty file.
        if (raw == null) {
            throw new CurriculumException(source, List.of("the file is empty"));
        }

        return raw;
    }

    /** Adds a problem for each duplicate or untitled stage. Returns the stage numbers seen. */
    private static Set<Integer> checkStages(List<Stage> stages, List<String> problems) {
        Set<Integer> stageNumbers = new HashSet<>();

        for (Stage stage : stages) {
            if (!stageNumbers.add(stage.number())) {
                problems.add("stage " + stage.number() + " is listed twice");
            }

            if (isBlank(stage.title())) {
                problems.add("stage " + stage.number() + " has no title");
            }
        }

        if (stages.isEmpty()) {
            problems.add("no stages are listed");
        }

        return stageNumbers;
    }

    /** Adds a problem for each mistake in a course's own fields. Returns the courses with valid ids. */
    private static Map<String, RawCourse> checkCourses(
            List<RawCourse> rawCourses, Set<Integer> stageNumbers, List<String> problems) {
        Map<String, RawCourse> coursesById = new HashMap<>();
        Set<Integer> courseNumbers = new HashSet<>();

        for (RawCourse course : rawCourses) {
            String name = describe(course);

            if (course.id() == null || !ID.matcher(course.id()).matches()) {
                problems.add(name + ": the id must be lowercase letters, digits and dashes");
                continue;
            }

            RawCourse earlierWithSameId = coursesById.put(course.id(), course);
            if (earlierWithSameId != null) {
                problems.add(name + " is listed twice");
            }

            if (isBlank(course.title())) {
                problems.add(name + " has no title");
            }

            if (course.weeks() == null || course.weeks() < 1) {
                problems.add(name + " needs weeks of 1 or more");
            }

            if (isOptional(course)) {
                if (course.stage() != null || course.number() != null) {
                    problems.add(name + " is optional, so it takes no stage or number");
                }
            } else {
                checkCoreCoursePlace(course, name, stageNumbers, courseNumbers, problems);
            }

            boolean hasUntitledLesson =
                    course.lessons() != null && course.lessons().stream().anyMatch(CurriculumLoader::isBlank);
            if (hasUntitledLesson) {
                problems.add(name + " has a lesson with no title");
            }

            checkCredit(course, name, problems);
        }

        return coursesById;
    }

    /** A credit has to point at lessons and a project the course really has, and say why. */
    private static void checkCredit(RawCourse course, String name, List<String> problems) {
        RawCredit credit = course.credit();
        if (credit == null) {
            return;
        }

        int lessonCount = lessonCount(course);
        for (Map.Entry<Integer, String> lesson : mapOrEmpty(credit.lessons()).entrySet()) {
            int index = lesson.getKey();
            if (index < 1 || index > lessonCount) {
                problems.add(name + " credits lesson " + index + ", which it doesn't have");
            }

            if (isBlank(lesson.getValue())) {
                problems.add(name + " credits lesson " + index + " without a note saying why");
            }
        }

        boolean hasProject = !isBlank(course.project());
        boolean mentionsProject = !isBlank(credit.project()) || !isBlank(credit.projectSoFar());
        if (mentionsProject && !hasProject) {
            problems.add(name + " credits a project, but it has none");
        }
    }

    /** Lessons listed by name, or one a week. */
    private static int lessonCount(RawCourse course) {
        boolean hasNamedLessons = course.lessons() != null && !course.lessons().isEmpty();
        if (hasNamedLessons) {
            return course.lessons().size();
        }

        if (course.weeks() == null) {
            return 0;
        }

        return course.weeks();
    }

    private static void checkCoreCoursePlace(
            RawCourse course,
            String name,
            Set<Integer> stageNumbers,
            Set<Integer> courseNumbers,
            List<String> problems) {
        if (course.number() == null) {
            problems.add(name + " needs a number");
        } else if (!courseNumbers.add(course.number())) {
            problems.add(name + " reuses number " + course.number());
        }

        if (course.stage() == null || !stageNumbers.contains(course.stage())) {
            problems.add(name + " needs one of the listed stages");
        }
    }

    /** Adds a problem for each prerequisite that is unknown, circular to itself or out of order. */
    private static void checkPrerequisites(Map<String, RawCourse> coursesById, List<String> problems) {
        for (RawCourse course : coursesById.values()) {
            for (String prerequisiteId : prerequisites(course)) {
                RawCourse prerequisite = coursesById.get(prerequisiteId);

                if (prerequisite == null) {
                    problems.add("course '" + course.id() + "' needs unknown course '" + prerequisiteId + "'");
                } else if (prerequisiteId.equals(course.id())) {
                    problems.add("course '" + course.id() + "' lists itself as a prerequisite");
                } else if (!isOptional(course)) {
                    checkCorePrerequisite(course, prerequisite, problems);
                }
            }
        }
    }

    private static void checkCorePrerequisite(RawCourse course, RawCourse prerequisite, List<String> problems) {
        if (isOptional(prerequisite)) {
            problems.add("core course '" + course.id() + "' can't need optional course '" + prerequisite.id() + "'");
            return;
        }

        boolean bothHaveStages = prerequisite.stage() != null && course.stage() != null;
        if (bothHaveStages && prerequisite.stage() > course.stage()) {
            problems.add("course '" + course.id() + "' (stage " + course.stage() + ") needs '" + prerequisite.id()
                    + "' from a later stage (" + prerequisite.stage() + ")");
        }
    }

    private static Course toCourse(RawCourse raw) {
        List<Lesson> lessons = new ArrayList<>();

        boolean hasNamedLessons = raw.lessons() != null && !raw.lessons().isEmpty();
        if (hasNamedLessons) {
            for (int i = 0; i < raw.lessons().size(); i++) {
                lessons.add(new Lesson(i + 1, raw.lessons().get(i).strip()));
            }
        } else {
            // No lessons listed: one lesson per week.
            for (int i = 1; i <= raw.weeks(); i++) {
                lessons.add(new Lesson(i, "Week " + i));
            }
        }

        return new Course(
                raw.id(),
                raw.number(),
                raw.stage(),
                raw.title().strip(),
                raw.materials(),
                raw.weeks(),
                raw.project(),
                List.copyOf(prerequisites(raw)),
                isOptional(raw),
                List.copyOf(lessons),
                toCredit(raw.credit()));
    }

    private static Credit toCredit(RawCredit raw) {
        if (raw == null) {
            return Credit.NONE;
        }

        return new Credit(
                textOrEmpty(raw.everything()),
                textOrEmpty(raw.project()),
                textOrEmpty(raw.projectSoFar()),
                mapOrEmpty(raw.lessons()));
    }

    private static String textOrEmpty(String text) {
        if (text == null) {
            return "";
        }

        return text.strip();
    }

    private static <K, V> Map<K, V> mapOrEmpty(Map<K, V> map) {
        if (map == null) {
            return Map.of();
        }

        return map;
    }

    private static List<String> prerequisites(RawCourse course) {
        return listOrEmpty(course.prerequisites());
    }

    private static boolean isOptional(RawCourse course) {
        return Boolean.TRUE.equals(course.optional());
    }

    private static String describe(RawCourse course) {
        if (course.id() == null) {
            return "a course with no id";
        }

        return "course '" + course.id() + "'";
    }

    /** Depth-first search; returns the first loop found as "a -> b -> a". */
    private static Optional<String> findCycle(Map<String, RawCourse> coursesById) {
        Map<String, VisitState> visitStates = new HashMap<>();

        for (String startId : coursesById.keySet()) {
            List<String> path = new ArrayList<>();
            Optional<String> loop = visit(startId, coursesById, visitStates, path);
            if (loop.isPresent()) {
                return loop;
            }
        }

        return Optional.empty();
    }

    private static Optional<String> visit(
            String courseId,
            Map<String, RawCourse> coursesById,
            Map<String, VisitState> visitStates,
            List<String> path) {
        VisitState state = visitStates.getOrDefault(courseId, VisitState.NOT_VISITED);

        if (state == VisitState.DONE) {
            return Optional.empty();
        }

        if (state == VisitState.VISITING) {
            // We came back to a course still on the path: that part of the path is a loop.
            List<String> loop = new ArrayList<>(path.subList(path.indexOf(courseId), path.size()));
            loop.add(courseId);
            return Optional.of(String.join(" -> ", loop));
        }

        visitStates.put(courseId, VisitState.VISITING);
        path.add(courseId);

        for (String prerequisiteId : prerequisites(coursesById.get(courseId))) {
            Optional<String> loop = visit(prerequisiteId, coursesById, visitStates, path);
            if (loop.isPresent()) {
                return loop;
            }
        }

        path.remove(path.size() - 1);
        visitStates.put(courseId, VisitState.DONE);
        return Optional.empty();
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static <T> List<T> listOrEmpty(List<T> list) {
        if (list == null) {
            return List.of();
        }

        return list;
    }

    /** Where a course is in the depth-first search for loops. */
    private enum VisitState {
        NOT_VISITED,
        VISITING,
        DONE
    }

    /** The YAML file as written, before any checks. Missing fields are null. */
    record RawFile(Integer hoursPerWeek, List<Stage> stages, List<RawCourse> courses) {}

    /** One course as written in the YAML. Missing fields are null. */
    record RawCourse(
            String id,
            Integer number,
            Integer stage,
            String title,
            String materials,
            Integer weeks,
            String project,
            List<String> prerequisites,
            Boolean optional,
            List<String> lessons,
            RawCredit credit) {}

    /** What's already done in a course, as written in the YAML. Missing fields are null. */
    record RawCredit(String everything, String project, String projectSoFar, Map<Integer, String> lessons) {}
}
