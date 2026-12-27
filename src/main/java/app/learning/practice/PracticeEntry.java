package app.learning.practice;

import java.time.Instant;
import java.time.LocalDate;

/** One practice session: what you worked on, your answer and the feedback on it. */
public record PracticeEntry(
        long id,
        String courseId,
        String title,
        String answerMd,
        String feedbackMd,
        int minutes,
        LocalDate practicedOn,
        Instant createdAt,
        Instant updatedAt) {}
