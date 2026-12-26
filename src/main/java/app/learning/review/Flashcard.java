package app.learning.review;

import java.time.Instant;

import app.learning.review.fsrs.Schedule;

/** A question/answer card. Front and back are Markdown and may hold $math$. */
public record Flashcard(long id, String courseId, String front, String back, Schedule schedule,
        Instant createdAt) {
}
