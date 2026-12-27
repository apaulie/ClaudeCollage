package app.learning.review.fsrs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/**
 * Expected values were produced by the reference implementation, py-fsrs 6.3.4,
 * with fuzzing turned off (see the README for the script).
 */
class FsrsSchedulerTest {

    private static final Instant START = Instant.parse("2027-01-01T12:00:00Z");
    private final FsrsScheduler fsrs = FsrsScheduler.withDefaults(null);

    @Test
    void goodEveryTimeGrowsTheIntervals() {
        Schedule c = Schedule.fresh(START);

        c = fsrs.review(c, Rating.GOOD, START);
        assertState(c, CardState.LEARNING, 1, 2.3065, 2.118103970459016, "2027-01-01T12:10:00Z");

        c = fsrs.review(c, Rating.GOOD, START.plus(Duration.ofMinutes(1)));
        assertState(c, CardState.REVIEW, null, 2.3065, 2.111214235785395, "2027-01-03T12:01:00Z");

        c = fsrs.review(c, Rating.GOOD, c.due());
        assertState(c, CardState.REVIEW, null, 10.971048263078135, 2.1043313908464483, "2027-01-14T12:01:00Z");

        c = fsrs.review(c, Rating.GOOD, c.due());
        assertState(c, CardState.REVIEW, null, 46.316858440073425, 2.0974554287524403, "2027-03-01T12:01:00Z");

        c = fsrs.review(c, Rating.GOOD, c.due());
        assertState(c, CardState.REVIEW, null, 162.99981577472244, 2.0905863426205262, "2027-08-11T12:01:00Z");
    }

    @Test
    void forgettingSendsACardBackToRelearning() {
        Schedule c = Schedule.fresh(START);

        c = fsrs.review(c, Rating.AGAIN, START);
        assertState(c, CardState.LEARNING, 0, 0.212, 6.4133, "2027-01-01T12:01:00Z");

        Instant t = START.plus(Duration.ofMinutes(1));
        c = fsrs.review(c, Rating.GOOD, t);
        assertState(c, CardState.LEARNING, 1, 0.24668918777567272, 6.402115069296838, "2027-01-01T12:11:00Z");

        t = t.plus(Duration.ofMinutes(10));
        c = fsrs.review(c, Rating.GOOD, t);
        assertState(c, CardState.REVIEW, null, 0.2842063592758949, 6.3909413235243795, "2027-01-02T12:11:00Z");

        c = fsrs.review(c, Rating.AGAIN, c.due());
        assertState(c, CardState.RELEARNING, 0, 0.12628381136404143, 8.798955323938301, "2027-01-02T12:21:00Z");

        c = fsrs.review(c, Rating.GOOD, c.due());
        assertState(c, CardState.REVIEW, null, 0.15204290443477528, 8.785384737911201, "2027-01-03T12:21:00Z");

        c = fsrs.review(c, Rating.EASY, c.due());
        assertState(c, CardState.REVIEW, null, 1.4770920974090094, 8.364745287689175, "2027-01-04T12:21:00Z");

        c = fsrs.review(c, Rating.HARD, c.due());
        assertState(c, CardState.REVIEW, null, 2.360558877830601, 8.899670088395318, "2027-01-06T12:21:00Z");
    }

    @Test
    void easyOnANewCardSkipsLearning() {
        Schedule c = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        assertState(c, CardState.REVIEW, null, 8.2956, 1.0, "2027-01-09T12:00:00Z");

        c = fsrs.review(c, Rating.GOOD, c.due());
        assertState(c, CardState.REVIEW, null, 38.90514998232684, 1.0, "2027-02-17T12:00:00Z");
    }

    @Test
    void hardOnTheFirstStepWaitsBetweenTheTwoSteps() {
        Schedule c = fsrs.review(Schedule.fresh(START), Rating.HARD, START);
        assertThat(c.state()).isEqualTo(CardState.LEARNING);
        assertThat(c.step()).isZero();
        assertThat(Duration.between(START, c.due())).isEqualTo(Duration.ofSeconds(330));
    }

    @Test
    void retrievabilityIsAboutNinetyPercentWhenACardComesDue() {
        Schedule c = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        assertThat(fsrs.retrievability(c, c.due())).isCloseTo(0.9, within(0.01));
        assertThat(fsrs.retrievability(Schedule.fresh(START), START)).isZero();
    }

    @Test
    void fuzzStaysWithinTheAllowedRange() {
        FsrsScheduler fuzzed = FsrsScheduler.withDefaults(new java.util.Random(42));
        Schedule base = fsrs.review(Schedule.fresh(START), Rating.EASY, START);
        Schedule later = fsrs.review(base, Rating.GOOD, base.due()); // 39 days without fuzz
        for (int i = 0; i < 200; i++) {
            Schedule f = fuzzed.review(base, Rating.GOOD, base.due());
            long days = Duration.between(base.due(), f.due()).toDays();
            assertThat(days).isBetween(35L, 43L);
        }
        assertThat(Duration.between(base.due(), later.due()).toDays()).isEqualTo(39);
    }

    private static void assertState(
            Schedule c, CardState state, Integer step, double stability, double difficulty, String due) {
        assertThat(c.state()).isEqualTo(state);
        assertThat(c.step()).isEqualTo(step);
        assertThat(c.stability()).isCloseTo(stability, within(1e-9));
        assertThat(c.difficulty()).isCloseTo(difficulty, within(1e-9));
        assertThat(c.due()).isEqualTo(Instant.parse(due));
    }
}
