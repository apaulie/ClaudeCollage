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

    public long insert(PracticeForm f, String courseId) {
        var keys = new GeneratedKeyHolder();
        jdbc.sql("""
                insert into practice_entry (course_id, title, answer_md, feedback_md, minutes, practiced_on)
                values (:course, :title, :answer, :feedback, :minutes, :day)
                """).params(params(f, courseId)).update(keys, "id");
        return keys.getKey().longValue();
    }

    public boolean update(long id, PracticeForm f, String courseId) {
        Map<String, Object> params = params(f, courseId);
        params.put("id", id);
        return jdbc.sql("""
                update practice_entry set course_id = :course, title = :title, answer_md = :answer,
                    feedback_md = :feedback, minutes = :minutes, practiced_on = :day, updated_at = now()
                where id = :id
                """).params(params).update() > 0;
    }

    public boolean delete(long id) {
        return jdbc.sql("delete from practice_entry where id = :id")
                        .param("id", id)
                        .update()
                > 0;
    }

    public Optional<PracticeEntry> findById(long id) {
        return jdbc.sql("select * from practice_entry where id = :id")
                .param("id", id)
                .query(this::map)
                .optional();
    }

    public List<PracticeEntry> findRecent(String courseId, int limit) {
        String where = courseId == null ? "" : "where course_id = :course ";
        var spec = jdbc.sql(
                        "select * from practice_entry " + where + "order by practiced_on desc, id desc limit :limit")
                .param("limit", limit);
        if (courseId != null) {
            spec = spec.param("course", courseId);
        }
        return spec.query(this::map).list();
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

    private static Map<String, Object> params(PracticeForm f, String courseId) {
        Map<String, Object> p = new HashMap<>();
        p.put("course", courseId);
        p.put("title", f.getTitle().strip());
        p.put("answer", f.getAnswerMd());
        p.put("feedback", f.getFeedbackMd() == null ? "" : f.getFeedbackMd());
        p.put("minutes", f.getMinutes());
        p.put("day", f.getPracticedOn());
        return p;
    }

    private PracticeEntry map(ResultSet rs, int row) throws SQLException {
        return new PracticeEntry(
                rs.getLong("id"),
                rs.getString("course_id"),
                rs.getString("title"),
                rs.getString("answer_md"),
                rs.getString("feedback_md"),
                rs.getInt("minutes"),
                rs.getObject("practiced_on", LocalDate.class),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }
}
