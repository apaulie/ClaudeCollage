package app.learning.reading;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import app.learning.support.Db;

@Repository
public class QuizAttemptRepository {

    private final JdbcClient jdbc;

    public QuizAttemptRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(
            String courseId, int lessonIndex, int correctCount, int questionCount, boolean passed, Instant takenAt) {
        jdbc.sql("""
                insert into quiz_attempt (course_id, lesson_index, correct_count, question_count, passed, taken_at)
                values (:course, :lesson, :correct, :questions, :passed, :takenAt)
                """)
                .param("course", courseId)
                .param("lesson", lessonIndex)
                .param("correct", correctCount)
                .param("questions", questionCount)
                .param("passed", passed)
                .param("takenAt", Db.ts(takenAt))
                .update();
    }

    /** The best attempt at one lesson's quiz: most right answers, then the most recent. */
    public Optional<QuizAttempt> findBest(String courseId, int lessonIndex) {
        return jdbc.sql("""
                select * from quiz_attempt where course_id = :course and lesson_index = :lesson
                order by correct_count * 1.0 / question_count desc, taken_at desc limit 1
                """)
                .param("course", courseId)
                .param("lesson", lessonIndex)
                .query(QuizAttemptRepository::toAttempt)
                .optional();
    }

    /** The best attempt at each lesson's quiz in a course, by lesson number. */
    public Map<Integer, QuizAttempt> findBestByLesson(String courseId) {
        List<QuizAttempt> attempts = jdbc.sql("""
                select distinct on (lesson_index) * from quiz_attempt where course_id = :course
                order by lesson_index, correct_count * 1.0 / question_count desc, taken_at desc
                """)
                .param("course", courseId)
                .query(QuizAttemptRepository::toAttempt)
                .list();

        Map<Integer, QuizAttempt> bestByLesson = new HashMap<>();
        for (QuizAttempt attempt : attempts) {
            bestByLesson.put(attempt.lessonIndex(), attempt);
        }

        return bestByLesson;
    }

    private static QuizAttempt toAttempt(ResultSet resultSet, int rowNumber) throws SQLException {
        return new QuizAttempt(
                resultSet.getString("course_id"),
                resultSet.getInt("lesson_index"),
                resultSet.getInt("correct_count"),
                resultSet.getInt("question_count"),
                resultSet.getBoolean("passed"),
                Db.instant(resultSet, "taken_at"));
    }
}
