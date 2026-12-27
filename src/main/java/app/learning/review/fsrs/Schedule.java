package app.learning.review.fsrs;

import java.time.Instant;

/**
 * The FSRS memory state of one card.
 *
 * <p>Some parts are null on purpose, matching the nullable columns of the flashcard table:
 * {@code stability}, {@code difficulty} and {@code lastReview} are null until the first review,
 * and {@code step} is null once the card has left the learning steps.
 */
public record Schedule(
        CardState state, Integer step, Double stability, Double difficulty, Instant due, Instant lastReview) {

    /** A brand-new card, due right away. */
    public static Schedule fresh(Instant now) {
        return new Schedule(CardState.LEARNING, 0, null, null, now, null);
    }
}
