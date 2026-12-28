package app.learning.reading;

import java.time.Instant;

/** One time a quiz was taken: how many were right out of how many, and whether it passed. */
public record QuizAttempt(
        String courseId, int lessonIndex, int correctCount, int questionCount, boolean passed, Instant takenAt) {

    public int percent() {
        return (int) Math.floor(100.0 * correctCount / questionCount);
    }
}
