package app.learning.practice;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import app.learning.support.Db;

@Repository
public class PracticeRepository {

    private final JdbcClient jdbc;

    public PracticeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(PracticeForm form, String courseId) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();

        jdbc.sql("""
                insert into practice_entry (course_id, title, answer_md, feedback_md, minutes, practiced_on)
                values (:course, :title, :answer, :feedback, :minutes, :day)
                """).params(params(form, courseId)).update(keys, "id");

        return keys.getKey().longValue();
    }

    public boolean update(long id, PracticeForm form, String courseId) {
        Map<String, Object> params = params(form, courseId);
        params.put("id", id);

        int updatedRows = jdbc.sql("""
                update practice_entry set course_id = :course, title = :title, answer_md = :answer,
                    feedback_md = :feedback, minutes = :minutes, practiced_on = :day, updated_at = now()
                where id = :id
                """).params(params).update();

        return updatedRows > 0;
    }

    public boolean delete(long id) {
        int deletedRows = jdbc.sql("delete from practice_entry where id = :id")
                .param("id", id)
                .update();

        return deletedRows > 0;
    }

    public Optional<PracticeEntry> findById(long id) {
        return jdbc.sql("select * from practice_entry where id = :id")
                .param("id", id)
                .query(this::toEntry)
                .optional();
    }

    /** The newest entries first. A null {@code courseId} means entries from every course. */
    public List<PracticeEntry> findRecent(String courseId, int limit) {
        if (courseId == null) {
            return jdbc.sql("select * from practice_entry order by practiced_on desc, id desc limit :limit")
                    .param("limit", limit)
                    .query(this::toEntry)
                    .list();
        }

        return jdbc.sql("""
                select * from practice_entry where course_id = :course
                order by practiced_on desc, id desc limit :limit
                """)
                .param("course", courseId)
                .param("limit", limit)
                .query(this::toEntry)
                .list();
    }

    /** Minutes logged from {@code from} up to and including {@code to}. */
    public int minutesBetween(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select coalesce(sum(minutes), 0) from practice_entry where practiced_on between :from and :to
                """)
                .param("from", from)
                .param("to", to)
                .query(Integer.class)
                .single();
    }

    public int minutesForCourse(String courseId) {
        return jdbc.sql("select coalesce(sum(minutes), 0) from practice_entry where course_id = :course")
                .param("course", courseId)
                .query(Integer.class)
                .single();
    }

    private static Map<String, Object> params(PracticeForm form, String courseId) {
        String feedback = form.getFeedbackMd();
        if (feedback == null) {
            feedback = "";
        }

        // A HashMap, not Map.of, because the course id may be null ("no course").
        Map<String, Object> params = new HashMap<>();
        params.put("course", courseId);
        params.put("title", form.getTitle().strip());
        params.put("answer", form.getAnswerMd());
        params.put("feedback", feedback);
        params.put("minutes", form.getMinutes());
        params.put("day", form.getPracticedOn());
        return params;
    }

    private PracticeEntry toEntry(ResultSet resultSet, int rowNumber) throws SQLException {
        return new PracticeEntry(
                resultSet.getLong("id"),
                resultSet.getString("course_id"),
                resultSet.getString("title"),
                resultSet.getString("answer_md"),
                resultSet.getString("feedback_md"),
                resultSet.getInt("minutes"),
                resultSet.getObject("practiced_on", LocalDate.class),
                Db.instant(resultSet, "created_at"),
                Db.instant(resultSet, "updated_at"));
    }
}
