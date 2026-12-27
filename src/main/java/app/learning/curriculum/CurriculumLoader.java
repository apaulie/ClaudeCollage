package app.learning.curriculum;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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

    private final YAMLMapper mapper = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    record RawFile(Integer hoursPerWeek, List<Stage> stages, List<RawCourse> courses) {}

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
            List<String> lessons) {}

    public Curriculum load(InputStream in, String source) {
        RawFile raw;
        try (in) {
            raw = mapper.readValue(in, RawFile.class);
        } catch (JacksonException | IOException e) {
            throw new CurriculumException(source, e);
        }
        if (raw == null) {
            throw new CurriculumException(source, List.of("the file is empty"));
        }
        List<String> problems = new ArrayList<>();
        List<Stage> stages = raw.stages() == null ? List.of() : raw.stages();
        List<RawCourse> rawCourses = raw.courses() == null ? List.of() : raw.courses();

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

        Map<String, RawCourse> byId = new HashMap<>();
        Set<Integer> numbers = new HashSet<>();
        for (RawCourse c : rawCourses) {
            String name = c.id() == null ? "a course with no id" : "course '" + c.id() + "'";
            if (c.id() == null || !ID.matcher(c.id()).matches()) {
                problems.add(name + ": the id must be lowercase letters, digits and dashes");
                continue;
            }
            if (byId.put(c.id(), c) != null) {
                problems.add(name + " is listed twice");
            }
            if (isBlank(c.title())) {
                problems.add(name + " has no title");
            }
            if (c.weeks() == null || c.weeks() < 1) {
                problems.add(name + " needs weeks of 1 or more");
            }
            if (Boolean.TRUE.equals(c.optional())) {
                if (c.stage() != null || c.number() != null) {
                    problems.add(name + " is optional, so it takes no stage or number");
                }
            } else {
                if (c.number() == null) {
                    problems.add(name + " needs a number");
                } else if (!numbers.add(c.number())) {
                    problems.add(name + " reuses number " + c.number());
                }
                if (c.stage() == null || !stageNumbers.contains(c.stage())) {
                    problems.add(name + " needs one of the listed stages");
                }
            }
            if (c.lessons() != null && c.lessons().stream().anyMatch(CurriculumLoader::isBlank)) {
                problems.add(name + " has a lesson with no title");
            }
        }

        for (RawCourse c : byId.values()) {
            for (String pre : prereqs(c)) {
                RawCourse p = byId.get(pre);
                if (p == null) {
                    problems.add("course '" + c.id() + "' needs unknown course '" + pre + "'");
                } else if (pre.equals(c.id())) {
                    problems.add("course '" + c.id() + "' lists itself as a prerequisite");
                } else if (!Boolean.TRUE.equals(c.optional())) {
                    if (Boolean.TRUE.equals(p.optional())) {
                        problems.add("core course '" + c.id() + "' can't need optional course '" + pre + "'");
                    } else if (p.stage() != null && c.stage() != null && p.stage() > c.stage()) {
                        problems.add("course '" + c.id() + "' (stage " + c.stage() + ") needs '" + pre
                                + "' from a later stage (" + p.stage() + ")");
                    }
                }
            }
        }
        if (problems.isEmpty()) {
            findCycle(byId).ifPresent(cycle -> problems.add("prerequisites form a loop: " + cycle));
        }
        if (!problems.isEmpty()) {
            throw new CurriculumException(source, problems);
        }

        List<Course> courses =
                rawCourses.stream().map(CurriculumLoader::toCourse).toList();
        int hours = raw.hoursPerWeek() == null ? 6 : raw.hoursPerWeek();
        return new Curriculum(hours, stages, courses);
    }

    private static Course toCourse(RawCourse c) {
        List<Lesson> lessons = new ArrayList<>();
        if (c.lessons() != null && !c.lessons().isEmpty()) {
            for (int i = 0; i < c.lessons().size(); i++) {
                lessons.add(new Lesson(i + 1, c.lessons().get(i).strip()));
            }
        } else {
            for (int i = 1; i <= c.weeks(); i++) {
                lessons.add(new Lesson(i, "Week " + i));
            }
        }
        return new Course(
                c.id(),
                c.number(),
                c.stage(),
                c.title().strip(),
                c.materials(),
                c.weeks(),
                c.project(),
                List.copyOf(prereqs(c)),
                Boolean.TRUE.equals(c.optional()),
                List.copyOf(lessons));
    }

    private static List<String> prereqs(RawCourse c) {
        return c.prerequisites() == null ? List.of() : c.prerequisites();
    }

    /** Depth-first search; returns the first loop found as "a -> b -> a". */
    private static java.util.Optional<String> findCycle(Map<String, RawCourse> byId) {
        Map<String, Integer> color = new HashMap<>(); // 1 = visiting, 2 = done
        for (String start : byId.keySet()) {
            List<String> path = new ArrayList<>();
            String loop = visit(start, byId, color, path);
            if (loop != null) {
                return java.util.Optional.of(loop);
            }
        }
        return java.util.Optional.empty();
    }

    private static String visit(String id, Map<String, RawCourse> byId, Map<String, Integer> color, List<String> path) {
        Integer state = color.get(id);
        if (state != null && state == 2) {
            return null;
        }
        if (state != null && state == 1) {
            List<String> loop = new ArrayList<>(path.subList(path.indexOf(id), path.size()));
            loop.add(id);
            return String.join(" -> ", loop);
        }
        color.put(id, 1);
        path.add(id);
        for (String pre : prereqs(byId.get(id))) {
            String loop = visit(pre, byId, color, path);
            if (loop != null) {
                return loop;
            }
        }
        path.remove(path.size() - 1);
        color.put(id, 2);
        return null;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
