package app.learning.progress;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CompletionRepository {

    private final JdbcClient jdbc;

    public CompletionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** What is done in every course that has anything done, by course id. */
    public Map<String, Done> findAll() {
        Map<String, Set<Integer>> doneLessonsByCourse = new HashMap<>();
        Set<String> coursesWithProjectDone = new HashSet<>();

        jdbc.sql("select course_id, item_type, item_index from completion").query(resultSet -> {
            String courseId = resultSet.getString("course_id");
            ItemType type = ItemType.valueOf(resultSet.getString("item_type"));

            if (type == ItemType.PROJECT) {
                coursesWithProjectDone.add(courseId);
            } else {
                Set<Integer> doneLessons =
                        doneLessonsByCourse.computeIfAbsent(courseId, newCourseId -> new HashSet<>());
                doneLessons.add(resultSet.getInt("item_index"));
            }
        });

        Set<String> courseIds = new HashSet<>(doneLessonsByCourse.keySet());
        courseIds.addAll(coursesWithProjectDone);

        Map<String, Done> doneByCourse = new HashMap<>();
        for (String courseId : courseIds) {
            Set<Integer> doneLessons = doneLessonsByCourse.getOrDefault(courseId, Set.of());
            boolean projectDone = coursesWithProjectDone.contains(courseId);
            doneByCourse.put(courseId, new Done(doneLessons, projectDone));
        }

        return doneByCourse;
    }

    public Done find(String courseId) {
        return findAll().getOrDefault(courseId, Done.NOTHING);
    }

    /** Flips one item between done and not done. Returns true when it is now done. */
    public boolean toggle(String courseId, ItemType type, int index) {
        int removedRows = jdbc.sql("""
                delete from completion where course_id = :course and item_type = :type and item_index = :index
                """)
                .param("course", courseId)
                .param("type", type.name())
                .param("index", index)
                .update();

        boolean wasDone = removedRows > 0;
        if (wasDone) {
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

    /** Marks an item done; nothing changes if it already was. */
    public void markDone(String courseId, ItemType type, int index) {
        jdbc.sql("""
                insert into completion (course_id, item_type, item_index) values (:course, :type, :index)
                on conflict do nothing
                """)
                .param("course", courseId)
                .param("type", type.name())
                .param("index", index)
                .update();
    }

    public enum ItemType {
        LESSON,
        PROJECT
    }

    /** What is done in one course: lesson indexes and whether the project is done. */
    public record Done(Set<Integer> lessons, boolean project) {
        static final Done NOTHING = new Done(Set.of(), false);
    }
}
