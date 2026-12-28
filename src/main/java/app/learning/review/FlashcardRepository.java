package app.learning.review;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import app.learning.review.fsrs.CardState;
import app.learning.review.fsrs.Rating;
import app.learning.review.fsrs.Schedule;
import app.learning.support.Db;

@Repository
public class FlashcardRepository {

    private final JdbcClient jdbc;

    public FlashcardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(String courseId, String front, String back, Schedule schedule) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();

        jdbc.sql("""
                insert into flashcard (course_id, front, back, state, step, stability, difficulty, due, last_review)
                values (:course, :front, :back, :state, :step, :stability, :difficulty, :due, :lastReview)
                """)
                .param("course", courseId)
                .param("front", front)
                .param("back", back)
                .params(scheduleParams(schedule))
                .update(keys, "id");

        return keys.getKey().longValue();
    }

    /** Inserts a card unless one with this source key exists. Returns true when it was inserted. */
    public boolean insertIfNewSource(String courseId, String sourceKey, String front, String back, Schedule schedule) {
        int insertedRows = jdbc.sql("""
                insert into flashcard (course_id, source_key, front, back, state, step, stability, difficulty, due,
                    last_review)
                values (:course, :sourceKey, :front, :back, :state, :step, :stability, :difficulty, :due, :lastReview)
                on conflict (source_key) do nothing
                """)
                .param("course", courseId)
                .param("sourceKey", sourceKey)
                .param("front", front)
                .param("back", back)
                .params(scheduleParams(schedule))
                .update();

        return insertedRows > 0;
    }

    public void updateContent(long id, String courseId, String front, String back) {
        jdbc.sql("""
                update flashcard set course_id = :course, front = :front, back = :back, updated_at = now()
                where id = :id
                """)
                .param("id", id)
                .param("course", courseId)
                .param("front", front)
                .param("back", back)
                .update();
    }

    public void updateSchedule(long id, Schedule schedule) {
        jdbc.sql("""
                update flashcard set state = :state, step = :step, stability = :stability,
                    difficulty = :difficulty, due = :due, last_review = :lastReview, updated_at = now()
                where id = :id
                """).param("id", id).params(scheduleParams(schedule)).update();
    }

    public void logReview(long cardId, Rating rating, Instant reviewedAt, Schedule after) {
        jdbc.sql("""
                insert into review_log (card_id, rating, reviewed_at, state, stability, difficulty, due)
                values (:card, :rating, :at, :state, :stability, :difficulty, :due)
                """)
                .param("card", cardId)
                .param("rating", rating.value())
                .param("at", Db.ts(reviewedAt))
                .param("state", after.state().value())
                .param("stability", after.stability())
                .param("difficulty", after.difficulty())
                .param("due", Db.ts(after.due()))
                .update();
    }

    public boolean delete(long id) {
        int deletedRows =
                jdbc.sql("delete from flashcard where id = :id").param("id", id).update();

        return deletedRows > 0;
    }

    public Optional<Flashcard> findById(long id) {
        return jdbc.sql("select * from flashcard where id = :id")
                .param("id", id)
                .query(this::toFlashcard)
                .optional();
    }

    /** The card that has waited longest, if any are due. */
    public Optional<Flashcard> findNextDue(Instant now) {
        return jdbc.sql("select * from flashcard where due <= :now order by due, id limit 1")
                .param("now", Db.ts(now))
                .query(this::toFlashcard)
                .optional();
    }

    public int countDue(Instant now) {
        return jdbc.sql("select count(*) from flashcard where due <= :now")
                .param("now", Db.ts(now))
                .query(Integer.class)
                .single();
    }

    /** Due times of every card due before {@code until}, for the review calendar. */
    public List<Instant> dueTimesBefore(Instant until) {
        return jdbc.sql("select due from flashcard where due < :until order by due")
                .param("until", Db.ts(until))
                .query((resultSet, rowNumber) -> Db.instant(resultSet, "due"))
                .list();
    }

    /** Every card, newest first. A null {@code courseId} means cards from every course. */
    public List<Flashcard> findAll(String courseId) {
        if (courseId == null) {
            return jdbc.sql("select * from flashcard order by created_at desc, id desc")
                    .query(this::toFlashcard)
                    .list();
        }
        return jdbc.sql("select * from flashcard where course_id = :course order by created_at desc, id desc")
                .param("course", courseId)
                .query(this::toFlashcard)
                .list();
    }

    public int countByCourse(String courseId) {
        return jdbc.sql("select count(*) from flashcard where course_id = :course")
                .param("course", courseId)
                .query(Integer.class)
                .single();
    }

    public int countAll() {
        return jdbc.sql("select count(*) from flashcard").query(Integer.class).single();
    }

    private static Map<String, Object> scheduleParams(Schedule schedule) {
        // A HashMap, not Map.of, because step, stability, difficulty and lastReview may be null.
        Map<String, Object> params = new HashMap<>();
        params.put("state", schedule.state().value());
        params.put("step", schedule.step());
        params.put("stability", schedule.stability());
        params.put("difficulty", schedule.difficulty());
        params.put("due", Db.ts(schedule.due()));
        params.put("lastReview", Db.ts(schedule.lastReview()));
        return params;
    }

    private Flashcard toFlashcard(ResultSet resultSet, int rowNumber) throws SQLException {
        Schedule schedule = new Schedule(
                CardState.of(resultSet.getInt("state")),
                Db.nullableInt(resultSet, "step"),
                Db.nullableDouble(resultSet, "stability"),
                Db.nullableDouble(resultSet, "difficulty"),
                Db.instant(resultSet, "due"),
                Db.instant(resultSet, "last_review"));
        return new Flashcard(
                resultSet.getLong("id"),
                resultSet.getString("course_id"),
                resultSet.getString("front"),
                resultSet.getString("back"),
                schedule,
                Db.instant(resultSet, "created_at"));
    }
}
