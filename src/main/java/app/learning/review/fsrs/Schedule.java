package app.learning.review.fsrs;

import java.time.Instant;

/**
 * The FSRS memory state of one card. {@code stability} and {@code difficulty}
 * are null until the first review; {@code step} is only set while learning.
 */
public record Schedule(
        CardState state,
        Integer step,
        Double stability,
        Double difficulty,
        Instant due,
        Instant lastReview) {

    /** A brand-new card, due right away. */
    public static Schedule fresh(Instant now) {
        return new Schedule(CardState.LEARNING, 0, null, null, now, null);
    }
}
