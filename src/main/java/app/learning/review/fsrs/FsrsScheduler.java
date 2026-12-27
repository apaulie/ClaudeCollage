package app.learning.review.fsrs;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The FSRS-6 spaced-repetition scheduler, ported from the reference Python
 * implementation (py-fsrs 6.3, MIT licence, https://github.com/open-spaced-repetition/py-fsrs).
 *
 * <p>Given a card's memory state and a rating, it returns the new state and when the
 * card is next due. New cards go through short learning steps (1 and 10 minutes),
 * then move to day-based reviews spaced so that you have about a 90% chance of
 * remembering each card when it comes back.
 */
public final class FsrsScheduler {

    /** FSRS-6 default parameters (w0 ... w20). */
    public static final double[] DEFAULT_PARAMETERS = {
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629,
        1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542
    };

    static final double STABILITY_MIN = 0.001;
    static final double MIN_DIFFICULTY = 1.0;
    static final double MAX_DIFFICULTY = 10.0;

    private final double[] w;
    private final double desiredRetention;
    private final List<Duration> learningSteps;
    private final List<Duration> relearningSteps;
    private final int maximumInterval;
    private final RandomGenerator fuzz;
    private final double decay;
    private final double factor;

    /**
     * @param fuzz random source for spreading out review days, or null for no fuzz
     */
    public FsrsScheduler(
            double[] parameters,
            double desiredRetention,
            List<Duration> learningSteps,
            List<Duration> relearningSteps,
            int maximumInterval,
            RandomGenerator fuzz) {
        if (parameters.length != 21) {
            throw new IllegalArgumentException("FSRS-6 needs 21 parameters, got " + parameters.length);
        }
        if (desiredRetention <= 0 || desiredRetention >= 1) {
            throw new IllegalArgumentException("Desired retention must be between 0 and 1");
        }
        this.w = parameters.clone();
        this.desiredRetention = desiredRetention;
        this.learningSteps = List.copyOf(learningSteps);
        this.relearningSteps = List.copyOf(relearningSteps);
        this.maximumInterval = maximumInterval;
        this.fuzz = fuzz;
        this.decay = -w[20];
        this.factor = Math.pow(0.9, 1 / decay) - 1;
    }

    /** The defaults used by py-fsrs: 90% retention, steps of 1 and 10 minutes, 10-minute relearning. */
    public static FsrsScheduler withDefaults(RandomGenerator fuzz) {
        return new FsrsScheduler(
                DEFAULT_PARAMETERS,
                0.9,
                List.of(Duration.ofMinutes(1), Duration.ofMinutes(10)),
                List.of(Duration.ofMinutes(10)),
                36500,
                fuzz);
    }

    /** Chance (0 to 1) that the card is remembered at {@code now}. */
    public double retrievability(Schedule card, Instant now) {
        if (card.lastReview() == null || card.stability() == null) {
            return 0;
        }
        long elapsedDays = Math.max(0, wholeDays(card.lastReview(), now));
        return Math.pow(1 + factor * elapsedDays / card.stability(), decay);
    }

    public Schedule review(Schedule card, Rating rating, Instant now) {
        Long daysSinceLast = card.lastReview() == null ? null : wholeDays(card.lastReview(), now);
        boolean sameDay = daysSinceLast != null && daysSinceLast < 1;

        CardState state = card.state();
        Integer step = card.step();
        Double stability = card.stability();
        Double difficulty = card.difficulty();
        Duration interval;

        switch (state) {
            case LEARNING, RELEARNING -> {
                if (stability == null || difficulty == null) {
                    stability = initialStability(rating);
                    difficulty = clampDifficulty(initialDifficulty(rating));
                } else if (sameDay) {
                    stability = shortTermStability(stability, rating);
                    difficulty = nextDifficulty(difficulty, rating);
                } else {
                    stability = nextStability(difficulty, stability, retrievability(card, now), rating);
                    difficulty = nextDifficulty(difficulty, rating);
                }
                List<Duration> steps = state == CardState.LEARNING ? learningSteps : relearningSteps;
                int current = step == null ? 0 : step;
                if (steps.isEmpty() || (current >= steps.size() && rating != Rating.AGAIN)) {
                    state = CardState.REVIEW;
                    step = null;
                    interval = Duration.ofDays(nextInterval(stability));
                } else {
                    switch (rating) {
                        case AGAIN -> {
                            step = 0;
                            interval = steps.get(0);
                        }
                        case HARD -> {
                            if (current == 0 && steps.size() == 1) {
                                interval = Duration.ofMillis(
                                        Math.round(steps.get(0).toMillis() * 1.5));
                            } else if (current == 0) {
                                interval = steps.get(0).plus(steps.get(1)).dividedBy(2);
                            } else {
                                interval = steps.get(current);
                            }
                            step = current;
                        }
                        case GOOD -> {
                            if (current + 1 == steps.size()) {
                                state = CardState.REVIEW;
                                step = null;
                                interval = Duration.ofDays(nextInterval(stability));
                            } else {
                                step = current + 1;
                                interval = steps.get(step);
                            }
                        }
                        case EASY -> {
                            state = CardState.REVIEW;
                            step = null;
                            interval = Duration.ofDays(nextInterval(stability));
                        }
                        default -> throw new IllegalStateException();
                    }
                }
            }
            case REVIEW -> {
                if (sameDay) {
                    stability = shortTermStability(stability, rating);
                } else {
                    stability = nextStability(difficulty, stability, retrievability(card, now), rating);
                }
                difficulty = nextDifficulty(difficulty, rating);
                if (rating == Rating.AGAIN && !relearningSteps.isEmpty()) {
                    state = CardState.RELEARNING;
                    step = 0;
                    interval = relearningSteps.get(0);
                } else {
                    interval = Duration.ofDays(nextInterval(stability));
                }
            }
            default -> throw new IllegalStateException("Unknown state " + state);
        }

        if (fuzz != null && state == CardState.REVIEW) {
            interval = fuzzed(interval);
        }
        return new Schedule(state, step, stability, difficulty, now.plus(interval), now);
    }

    // --- the FSRS-6 formulas ---

    double initialStability(Rating rating) {
        return clampStability(w[rating.value() - 1]);
    }

    double initialDifficulty(Rating rating) {
        return w[4] - Math.exp(w[5] * (rating.value() - 1)) + 1;
    }

    long nextInterval(double stability) {
        double days = (stability / factor) * (Math.pow(desiredRetention, 1 / decay) - 1);
        long rounded = (long) Math.rint(days); // Python's round(): halves go to the even number
        return Math.min(Math.max(rounded, 1), maximumInterval);
    }

    double shortTermStability(double stability, Rating rating) {
        double increase = Math.exp(w[17] * (rating.value() - 3 + w[18])) * Math.pow(stability, -w[19]);
        if (rating != Rating.AGAIN) {
            increase = Math.max(increase, 1.0);
        }
        return clampStability(stability * increase);
    }

    double nextDifficulty(double difficulty, Rating rating) {
        double delta = -(w[6] * (rating.value() - 3));
        double damped = difficulty + (10.0 - difficulty) * delta / 9.0;
        double reverted = w[7] * initialDifficulty(Rating.EASY) + (1 - w[7]) * damped;
        return clampDifficulty(reverted);
    }

    double nextStability(double difficulty, double stability, double retrievability, Rating rating) {
        double next = rating == Rating.AGAIN
                ? forgetStability(difficulty, stability, retrievability)
                : recallStability(difficulty, stability, retrievability, rating);
        return clampStability(next);
    }

    private double forgetStability(double difficulty, double stability, double r) {
        double longTerm =
                w[11] * Math.pow(difficulty, -w[12]) * (Math.pow(stability + 1, w[13]) - 1) * Math.exp((1 - r) * w[14]);
        double shortTerm = stability / Math.exp(w[17] * w[18]);
        return Math.min(longTerm, shortTerm);
    }

    private double recallStability(double difficulty, double stability, double r, Rating rating) {
        double hardPenalty = rating == Rating.HARD ? w[15] : 1;
        double easyBonus = rating == Rating.EASY ? w[16] : 1;
        return stability
                * (1
                        + Math.exp(w[8])
                                * (11 - difficulty)
                                * Math.pow(stability, -w[9])
                                * (Math.exp((1 - r) * w[10]) - 1)
                                * hardPenalty
                                * easyBonus);
    }

    private Duration fuzzed(Duration interval) {
        long days = interval.toDays();
        if (days < 2.5) {
            return interval;
        }
        double delta = 1.0;
        delta += 0.15 * Math.max(Math.min(days, 7.0) - 2.5, 0.0);
        delta += 0.1 * Math.max(Math.min(days, 20.0) - 7.0, 0.0);
        delta += 0.05 * Math.max(days - 20.0, 0.0);
        long min = (long) Math.rint(days - delta);
        long max = (long) Math.rint(days + delta);
        min = Math.max(2, min);
        max = Math.min(max, maximumInterval);
        min = Math.min(min, max);
        long fuzzedDays = (long) Math.floor(fuzz.nextDouble() * (max - min + 1) + min);
        return Duration.ofDays(Math.min(fuzzedDays, maximumInterval));
    }

    private static double clampDifficulty(double d) {
        return Math.min(Math.max(d, MIN_DIFFICULTY), MAX_DIFFICULTY);
    }

    private static double clampStability(double s) {
        return Math.max(s, STABILITY_MIN);
    }

    /** Whole days between two instants, rounded down like Python's timedelta.days. */
    private static long wholeDays(Instant from, Instant to) {
        return Math.floorDiv(Duration.between(from, to).getSeconds(), 86_400L);
    }
}
