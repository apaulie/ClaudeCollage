package app.learning.review.fsrs;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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

    private static final int PARAMETER_COUNT = 21;
    private static final long SECONDS_PER_DAY = 86_400L;

    /** The 21 FSRS parameters. weights[0] is w0 in the FSRS formulas, weights[20] is w20. */
    private final double[] weights;

    private final double desiredRetention;
    private final List<Duration> learningSteps;
    private final List<Duration> relearningSteps;
    private final int maximumIntervalDays;
    private final Optional<RandomGenerator> fuzzSource;
    private final double decay;
    private final double factor;

    /**
     * @param fuzzSource random source for spreading out review days; empty for no fuzz
     */
    public FsrsScheduler(
            double[] parameters,
            double desiredRetention,
            List<Duration> learningSteps,
            List<Duration> relearningSteps,
            int maximumIntervalDays,
            Optional<RandomGenerator> fuzzSource) {
        if (parameters.length != PARAMETER_COUNT) {
            throw new IllegalArgumentException("FSRS-6 needs 21 parameters, got " + parameters.length);
        }

        if (desiredRetention <= 0 || desiredRetention >= 1) {
            throw new IllegalArgumentException("Desired retention must be between 0 and 1");
        }

        this.weights = parameters.clone();
        this.desiredRetention = desiredRetention;
        this.learningSteps = List.copyOf(learningSteps);
        this.relearningSteps = List.copyOf(relearningSteps);
        this.maximumIntervalDays = maximumIntervalDays;
        this.fuzzSource = fuzzSource;
        this.decay = -weights[20];
        this.factor = Math.pow(0.9, 1 / decay) - 1;
    }

    /**
     * The defaults used by py-fsrs, with no fuzz: 90% retention, learning steps of
     * 1 and 10 minutes, one 10-minute relearning step. Every result is predictable.
     */
    public static FsrsScheduler withDefaults() {
        return defaultScheduler(Optional.empty());
    }

    /** The same defaults, with review days spread out a little by {@code fuzzSource}. */
    public static FsrsScheduler withDefaultsAndFuzz(RandomGenerator fuzzSource) {
        return defaultScheduler(Optional.of(fuzzSource));
    }

    private static FsrsScheduler defaultScheduler(Optional<RandomGenerator> fuzzSource) {
        List<Duration> learningSteps = List.of(Duration.ofMinutes(1), Duration.ofMinutes(10));
        List<Duration> relearningSteps = List.of(Duration.ofMinutes(10));
        int maximumIntervalDays = 36500;

        return new FsrsScheduler(
                DEFAULT_PARAMETERS, 0.9, learningSteps, relearningSteps, maximumIntervalDays, fuzzSource);
    }

    /** Chance (0 to 1) that the card is remembered at {@code now}. */
    public double retrievability(Schedule card, Instant now) {
        // A card that has never been reviewed has no last review or stability (both null).
        if (card.lastReview() == null || card.stability() == null) {
            return 0;
        }

        long elapsedDays = Math.max(0, wholeDays(card.lastReview(), now));
        return Math.pow(1 + factor * elapsedDays / card.stability(), decay);
    }

    /** Applies one rating to a card and returns its new memory state and due time. */
    public Schedule review(Schedule card, Rating rating, Instant now) {
        MemoryState memory = updatedMemory(card, rating, now);

        NextStep nextStep = switch (card.state()) {
            case LEARNING, RELEARNING -> nextLearningStep(card, rating, memory.stability());
            case REVIEW -> nextReviewStep(rating, memory.stability());
        };

        Duration interval = nextStep.interval();
        if (fuzzSource.isPresent() && nextStep.state() == CardState.REVIEW) {
            interval = fuzzed(interval, fuzzSource.get());
        }

        return new Schedule(
                nextStep.state(), nextStep.step(), memory.stability(), memory.difficulty(), now.plus(interval), now);
    }

    // --- choosing the new memory state ---

    private MemoryState updatedMemory(Schedule card, Rating rating, Instant now) {
        // Stability and difficulty are null until the card's first review.
        boolean firstReview = card.stability() == null || card.difficulty() == null;
        if (firstReview) {
            double stability = initialStability(rating);
            double difficulty = clampDifficulty(initialDifficulty(rating));
            return new MemoryState(stability, difficulty);
        }

        double stability = updatedStability(card, rating, now);
        double difficulty = nextDifficulty(card.difficulty(), rating);
        return new MemoryState(stability, difficulty);
    }

    private double updatedStability(Schedule card, Rating rating, Instant now) {
        if (reviewedEarlierToday(card, now)) {
            return shortTermStability(card.stability(), rating);
        }

        double retrievability = retrievability(card, now);
        return nextStability(card.difficulty(), card.stability(), retrievability, rating);
    }

    private static boolean reviewedEarlierToday(Schedule card, Instant now) {
        if (card.lastReview() == null) {
            return false;
        }

        return wholeDays(card.lastReview(), now) < 1;
    }

    // --- choosing when the card comes back ---

    /** For cards in LEARNING or RELEARNING: move through the short steps, or graduate. */
    private NextStep nextLearningStep(Schedule card, Rating rating, double stability) {
        List<Duration> steps = relearningSteps;
        if (card.state() == CardState.LEARNING) {
            steps = learningSteps;
        }

        // A learning card normally has a step; treat a missing one as the first step.
        int currentStep = 0;
        if (card.step() != null) {
            currentStep = card.step();
        }

        boolean pastLastStep = currentStep >= steps.size() && rating != Rating.AGAIN;
        if (steps.isEmpty() || pastLastStep) {
            return graduate(stability);
        }

        return switch (rating) {
            case AGAIN -> new NextStep(card.state(), 0, steps.get(0));
            case HARD -> new NextStep(card.state(), currentStep, hardStepInterval(steps, currentStep));
            case GOOD -> nextStepAfterGood(card.state(), steps, currentStep, stability);
            case EASY -> graduate(stability);
        };
    }

    private static Duration hardStepInterval(List<Duration> steps, int currentStep) {
        if (currentStep == 0 && steps.size() == 1) {
            long oneAndAHalfSteps = Math.round(steps.get(0).toMillis() * 1.5);
            return Duration.ofMillis(oneAndAHalfSteps);
        }

        if (currentStep == 0) {
            return steps.get(0).plus(steps.get(1)).dividedBy(2);
        }

        return steps.get(currentStep);
    }

    private NextStep nextStepAfterGood(CardState state, List<Duration> steps, int currentStep, double stability) {
        boolean onLastStep = currentStep + 1 == steps.size();
        if (onLastStep) {
            return graduate(stability);
        }

        int nextStep = currentStep + 1;
        return new NextStep(state, nextStep, steps.get(nextStep));
    }

    /** For cards in REVIEW: forgetting sends the card back to relearning, anything else waits days. */
    private NextStep nextReviewStep(Rating rating, double stability) {
        if (rating == Rating.AGAIN && !relearningSteps.isEmpty()) {
            return new NextStep(CardState.RELEARNING, 0, relearningSteps.get(0));
        }

        return graduate(stability);
    }

    /** The card moves to (or stays in) REVIEW and comes back after a number of days. */
    private NextStep graduate(double stability) {
        Duration interval = Duration.ofDays(nextIntervalDays(stability));
        return new NextStep(CardState.REVIEW, null, interval);
    }

    // --- the FSRS-6 formulas ---

    double initialStability(Rating rating) {
        return clampStability(weights[rating.value() - 1]);
    }

    double initialDifficulty(Rating rating) {
        return weights[4] - Math.exp(weights[5] * (rating.value() - 1)) + 1;
    }

    long nextIntervalDays(double stability) {
        double days = (stability / factor) * (Math.pow(desiredRetention, 1 / decay) - 1);

        // Math.rint rounds halves to the even number, like Python's round().
        long rounded = (long) Math.rint(days);

        long atLeastOneDay = Math.max(rounded, 1);
        return Math.min(atLeastOneDay, maximumIntervalDays);
    }

    double shortTermStability(double stability, Rating rating) {
        double exponent = weights[17] * (rating.value() - 3 + weights[18]);
        double increase = Math.exp(exponent) * Math.pow(stability, -weights[19]);

        if (rating != Rating.AGAIN) {
            increase = Math.max(increase, 1.0);
        }

        return clampStability(stability * increase);
    }

    double nextDifficulty(double difficulty, Rating rating) {
        double delta = -(weights[6] * (rating.value() - 3));
        double damped = difficulty + (10.0 - difficulty) * delta / 9.0;
        double reverted = weights[7] * initialDifficulty(Rating.EASY) + (1 - weights[7]) * damped;
        return clampDifficulty(reverted);
    }

    double nextStability(double difficulty, double stability, double retrievability, Rating rating) {
        if (rating == Rating.AGAIN) {
            return clampStability(forgetStability(difficulty, stability, retrievability));
        }

        return clampStability(recallStability(difficulty, stability, retrievability, rating));
    }

    private double forgetStability(double difficulty, double stability, double retrievability) {
        double difficultyPart = weights[11] * Math.pow(difficulty, -weights[12]);
        double stabilityPart = Math.pow(stability + 1, weights[13]) - 1;
        double retrievabilityPart = Math.exp((1 - retrievability) * weights[14]);
        double longTerm = difficultyPart * stabilityPart * retrievabilityPart;

        double shortTerm = stability / Math.exp(weights[17] * weights[18]);

        return Math.min(longTerm, shortTerm);
    }

    private double recallStability(double difficulty, double stability, double retrievability, Rating rating) {
        double hardPenalty = 1;
        if (rating == Rating.HARD) {
            hardPenalty = weights[15];
        }

        double easyBonus = 1;
        if (rating == Rating.EASY) {
            easyBonus = weights[16];
        }

        double growth = Math.exp(weights[8])
                * (11 - difficulty)
                * Math.pow(stability, -weights[9])
                * (Math.exp((1 - retrievability) * weights[10]) - 1);

        return stability * (1 + growth * hardPenalty * easyBonus);
    }

    /** Spreads review days out a little so cards added together don't all come back together. */
    private Duration fuzzed(Duration interval, RandomGenerator random) {
        long days = interval.toDays();
        if (days < 2.5) {
            return interval;
        }

        double delta = 1.0;
        delta += 0.15 * Math.max(Math.min(days, 7.0) - 2.5, 0.0);
        delta += 0.1 * Math.max(Math.min(days, 20.0) - 7.0, 0.0);
        delta += 0.05 * Math.max(days - 20.0, 0.0);

        long latestDay = Math.min((long) Math.rint(days + delta), maximumIntervalDays);
        long earliestDay = Math.max(2, (long) Math.rint(days - delta));
        earliestDay = Math.min(earliestDay, latestDay);

        long dayCount = latestDay - earliestDay + 1;
        long fuzzedDays = (long) Math.floor(random.nextDouble() * dayCount + earliestDay);

        return Duration.ofDays(Math.min(fuzzedDays, maximumIntervalDays));
    }

    private static double clampDifficulty(double difficulty) {
        return Math.min(Math.max(difficulty, MIN_DIFFICULTY), MAX_DIFFICULTY);
    }

    private static double clampStability(double stability) {
        return Math.max(stability, STABILITY_MIN);
    }

    /** Whole days between two instants, rounded down like Python's timedelta.days. */
    private static long wholeDays(Instant from, Instant to) {
        return Math.floorDiv(Duration.between(from, to).getSeconds(), SECONDS_PER_DAY);
    }

    /** Stability and difficulty after a review. */
    private record MemoryState(double stability, double difficulty) {}

    /**
     * Where the card goes next. {@code step} is null for cards in REVIEW, which have no
     * learning step; it is stored as a null in the database column of the same name.
     */
    private record NextStep(CardState state, Integer step, Duration interval) {}
}
