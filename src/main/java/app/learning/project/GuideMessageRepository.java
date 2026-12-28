package app.learning.project;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import app.learning.support.Db;

@Repository
public class GuideMessageRepository {

    private final JdbcClient jdbc;

    public GuideMessageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(String courseId, GuideRole role, String body, Instant createdAt) {
        jdbc.sql("""
                insert into guide_message (course_id, role, body, created_at) values (:course, :role, :body, :createdAt)
                """)
                .param("course", courseId)
                .param("role", role.name())
                .param("body", body)
                .param("createdAt", Db.ts(createdAt))
                .update();
    }

    /** The newest {@code limit} messages of one project's conversation, oldest first. */
    public List<GuideMessage> findLatest(String courseId, int limit) {
        List<GuideMessage> newestFirst = jdbc.sql("""
                select * from guide_message where course_id = :course order by id desc limit :limit
                """)
                .param("course", courseId)
                .param("limit", limit)
                .query(GuideMessageRepository::toMessage)
                .list();

        List<GuideMessage> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);
        return oldestFirst;
    }

    /** Messages you sent to the guide since a moment, across every project. */
    public int countUserMessagesSince(Instant since) {
        return jdbc.sql("select count(*) from guide_message where role = 'USER' and created_at >= :since")
                .param("since", Db.ts(since))
                .query(Integer.class)
                .single();
    }

    public void deleteConversation(String courseId) {
        jdbc.sql("delete from guide_message where course_id = :course")
                .param("course", courseId)
                .update();
    }

    private static GuideMessage toMessage(ResultSet resultSet, int rowNumber) throws SQLException {
        return new GuideMessage(
                resultSet.getLong("id"),
                resultSet.getString("course_id"),
                GuideRole.valueOf(resultSet.getString("role")),
                resultSet.getString("body"),
                Db.instant(resultSet, "created_at"));
    }
}
