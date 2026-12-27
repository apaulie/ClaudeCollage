package app.learning.progress;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CompletionRepository {

    public enum ItemType {
        LESSON,
        PROJECT
    }

    /** What is done in one course: lesson indexes and whether the project is done. */
    public record Done(Set<Integer> lessons, boolean project) {
        static final Done NOTHING = new Done(Set.of(), false);
    }

    private final JdbcClient jdbc;

    public CompletionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Done> findAll() {
        Map<String, Set<Integer>> lessons = new HashMap<>();
        Set<String> projects = new HashSet<>();
        jdbc.sql("select course_id, item_type, item_index from completion").query(rs -> {
            String course = rs.getString("course_id");
            if (ItemType.valueOf(rs.getString("item_type")) == ItemType.PROJECT) {
                projects.add(course);
            } else {
                lessons.computeIfAbsent(course, k -> new HashSet<>()).add(rs.getInt("item_index"));
            }
        });
        Map<String, Done> result = new HashMap<>();
        Set<String> courses = new HashSet<>(lessons.keySet());
        courses.addAll(projects);
        for (String course : courses) {
            result.put(course, new Done(lessons.getOrDefault(course, Set.of()), projects.contains(course)));
        }
        return result;
    }

    public Done find(String courseId) {
        return findAll().getOrDefault(courseId, Done.NOTHING);
    }

    /** Flips one item between done and not done. Returns true when it is now done. */
    public boolean toggle(String courseId, ItemType type, int index) {
        int removed = jdbc.sql("""
                delete from completion where course_id = :course and item_type = :type and item_index = :index
                """)
                .param("course", courseId)
                .param("type", type.name())
                .param("index", index)
                .update();
        if (removed > 0) {
            return false;
        }
        jdbc.sql("""
                insert into completion (course_id, item_type, item_index) values (:course, :type, :index)
                on conflict do nothing
                """)
                .param("course", courseId)
                .param("type", type.name())
                .param("index", index)
                .update();
        return true;
    }
}
