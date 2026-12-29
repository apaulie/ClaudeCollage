package app.learning.writeup;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import app.learning.support.Db;

@Repository
public class WriteupRepository {

    private final JdbcClient jdbc;

    public WriteupRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** A null {@code courseId} means the write-up isn't tied to a course. */
    public long insert(String projectName, String courseId) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();

        // A HashMap, not Map.of, because the course id may be null.
        Map<String, Object> params = new HashMap<>();
        params.put("name", projectName);
        params.put("course", courseId);

        jdbc.sql("insert into writeup (project_name, course_id) values (:name, :course)")
                .params(params)
                .update(keys, "id");

        return keys.getKey().longValue();
    }

    public Optional<Writeup> findById(long id) {
        return jdbc.sql("select * from writeup where id = :id")
                .param("id", id)
                .query(this::toWriteup)
                .optional();
    }

    /** The most recently worked on first. */
    public List<Writeup> findAll() {
        return jdbc.sql("select * from writeup order by updated_at desc, id desc")
                .query(this::toWriteup)
                .list();
    }

    public boolean rename(long id, String projectName) {
        int updatedRows = jdbc.sql("update writeup set project_name = :name, updated_at = now() where id = :id")
                .param("name", projectName)
                .param("id", id)
                .update();

        return updatedRows > 0;
    }

    public boolean delete(long id) {
        int deletedRows =
                jdbc.sql("delete from writeup where id = :id").param("id", id).update();

        return deletedRows > 0;
    }

    public Map<String, String> answers(long writeupId, WriteupKind kind) {
        Map<String, String> answerByQuestion = new HashMap<>();

        jdbc.sql("select question, answer from writeup_answer where writeup_id = :id and form = :form")
                .param("id", writeupId)
                .param("form", kind.name())
                .query((resultSet, rowNumber) ->
                        answerByQuestion.put(resultSet.getString("question"), resultSet.getString("answer")))
                .list();

        return answerByQuestion;
    }

    /** How many questions have an answer, per form. */
    public Map<WriteupKind, Integer> answeredCounts(long writeupId) {
        Map<WriteupKind, Integer> countByKind = new HashMap<>();

        jdbc.sql("""
                select form, count(*) as answered from writeup_answer
                where writeup_id = :id and answer <> ''
                group by form
                """)
                .param("id", writeupId)
                .query((resultSet, rowNumber) ->
                        countByKind.put(WriteupKind.valueOf(resultSet.getString("form")), resultSet.getInt("answered")))
                .list();

        return countByKind;
    }

    /** Saves every answer given, replacing the old ones, and marks the write-up as just worked on. */
    public void saveAnswers(long writeupId, WriteupKind kind, Map<String, String> answerByQuestion) {
        for (Map.Entry<String, String> answer : answerByQuestion.entrySet()) {
            jdbc.sql("""
                    insert into writeup_answer (writeup_id, form, question, answer)
                    values (:id, :form, :question, :answer)
                    on conflict (writeup_id, form, question) do update set answer = excluded.answer
                    """)
                    .param("id", writeupId)
                    .param("form", kind.name())
                    .param("question", answer.getKey())
                    .param("answer", answer.getValue())
                    .update();
        }

        jdbc.sql("update writeup set updated_at = now() where id = :id")
                .param("id", writeupId)
                .update();
    }

    private Writeup toWriteup(ResultSet resultSet, int rowNumber) throws SQLException {
        return new Writeup(
                resultSet.getLong("id"),
                resultSet.getString("project_name"),
                Optional.ofNullable(resultSet.getString("course_id")),
                Db.instant(resultSet, "created_at"),
                Db.instant(resultSet, "updated_at"));
    }
}
