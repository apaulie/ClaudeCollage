package app.learning.review.fsrs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;

import org.junit.jupiter.api.Test;

/**
 * Expected values were produced by the reference implementation, py-fsrs 6.3.4,
 * with fuzzing turned off (see the README for the script).
 */
class FsrsSchedulerTest {

    private static final Instant START = Instant.parse("2027-01-01T12:00:00Z");
    private final FsrsScheduler fsrs = FsrsScheduler.withDefaults();

    @Test
    void goodEveryTimeGrowsTheIntervals() {
        Schedule card = Schedule.fresh(START);

        card = fsrs.review(card, Rating.GOOD, START);
        assertState(card, CardState.LEARNING, 1, 2.3065, 2.118103970459016, "2027-01-01T12:10:00Z");

        card = fsrs.review(card, Rating.GOOD, START.plus(Duration.ofMinutes(1)));
        assertState(card, CardState.REVIEW, null, 2.3065, 2.111214235785395, "2027-01-03T12:01:00Z");

        card = fsrs.review(card, Rating.GOOD, card.due());
        assertState(card, CardState.REVIEW, null, 10.971048263078135, 2.1043313908464483, "2027-01-14T12:01:00Z");

        card = fsrs.review(card, Rating.GOOD, card.due());
        assertState(card, CardState.REVIEW, null, 46.316858440073425, 2.0974554287524403, "2027-03-01T12:01:00Z");

        card = fsrs.review(card, Rating.GOOD, card.due());
        assertState(card, CardState.REVIEW, null, 162.99981577472244, 2.0905863426205262, "2027-08-11T12:01:00Z");
    }

    @Test
    void forgettingSendsACardBackToRelearning() {
        Schedule card = Schedule.fresh(START);

        card = fsrs.review(card, Rating.AGAIN, START);
        assertState(card, CardState.LEARNING, 0, 0.212, 6.4133, "2027-01-01T12:01:00Z");

        Instant reviewTime = START.plus(Duration.ofMinutes(1));
        card = fsrs.review(card, Rating.GOOD, reviewTime);
        assertState(card, CardState.LEARNING, 1, 0.24668918777567272, 6.402115069296838, "2027-01-01T12:11:00Z");

        reviewTime = reviewTime.plus(Duration.ofMinutes(10));
        card = fsrs.review(card, Rating.GOOD, reviewTime);
        assertState(card, CardState.REVIEW, null, 0.2842063592758949, 6.3909413235243795, "2027-01-02T12:11:00Z");

        card = fsrs.review(card, Rating.AGAIN, card.due());
        assertState(card, CardState.RELEARNING, 0, 0.12628381136404143, 8.798955323938301, "2027-01-02T12:21:00Z");

        card = fsrs.review(card, Rating.GOOD, card.due());
        assertState(card, CardState.REVIEW, null, 0.15204290443477528, 8.785384737911201, "2027-01-03T12:21:00Z");

        card = fsrs.review(card, Rating.EASY, card.due());
        assertState(card, CardState.REVIEW, null, 1.4770920974090094, 8.364745287689175, "2027-01-04T12:21:00Z");

        card = fsrs.review(card, Rating.HARD, card.due());
        assertState(card, CardState.REVIEW, null, 2.360558877830601, 8.899670088395318, "2027-01-06T12:21:00Z");
    }

    @Test
    void easyOnANewCardSkipsLearning() {
        Schedule card = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        assertState(card, CardState.REVIEW, null, 8.2956, 1.0, "2027-01-09T12:00:00Z");

        card = fsrs.review(card, Rating.GOOD, card.due());
        assertState(card, CardState.REVIEW, null, 38.90514998232684, 1.0, "2027-02-17T12:00:00Z");
    }

    @Test
    void hardOnTheFirstStepWaitsBetweenTheTwoSteps() {
        Schedule card = fsrs.review(Schedule.fresh(START), Rating.HARD, START);
        assertThat(card.state()).isEqualTo(CardState.LEARNING);
        assertThat(card.step()).isZero();
        assertThat(Duration.between(START, card.due())).isEqualTo(Duration.ofSeconds(330));
    }

    @Test
    void retrievabilityIsAboutNinetyPercentWhenACardComesDue() {
        Schedule card = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        assertThat(fsrs.retrievability(card, card.due())).isCloseTo(0.9, within(0.01));
        assertThat(fsrs.retrievability(Schedule.fresh(START), START)).isZero();
    }

    @Test
    void fuzzStaysWithinTheAllowedRange() {
        FsrsScheduler fuzzed = FsrsScheduler.withDefaultsAndFuzz(new Random(42));
        Schedule base = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        Schedule later = fsrs.review(base, Rating.GOOD, base.due()); // 39 days without fuzz
        for (int i = 0; i < 200; i++) {
            Schedule fuzzedCard = fuzzed.review(base, Rating.GOOD, base.due());
            long days = Duration.between(base.due(), fuzzedCard.due()).toDays();
            assertThat(days).isBetween(35L, 43L);
        }
        assertThat(Duration.between(base.due(), later.due()).toDays()).isEqualTo(39);
    }

    private static void assertState(
            Schedule card, CardState state, Integer step, double stability, double difficulty, String due) {
        assertThat(card.state()).isEqualTo(state);
        assertThat(card.step()).isEqualTo(step);
        assertThat(card.stability()).isCloseTo(stability, within(1e-9));
        assertThat(card.difficulty()).isCloseTo(difficulty, within(1e-9));
        assertThat(card.due()).isEqualTo(Instant.parse(due));
    }
}
