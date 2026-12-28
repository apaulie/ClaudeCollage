package app.learning.review;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.AppProperties;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.review.fsrs.FsrsScheduler;
import app.learning.review.fsrs.Rating;
import app.learning.review.fsrs.Schedule;

@Service
public class ReviewService {

    private final FlashcardRepository cards;
    private final Curriculum curriculum;
    private final Clock clock;
    private final ZoneId zone;

    /** Schedules real reviews. java.util.Random is thread-safe, so one instance serves every request. */
    private final FsrsScheduler scheduler = FsrsScheduler.withDefaultsAndFuzz(new Random());

    /** Works out the times shown on the rating buttons. No fuzz, so the preview is predictable. */
    private final FsrsScheduler previewScheduler = FsrsScheduler.withDefaults();

    public ReviewService(FlashcardRepository cards, Curriculum curriculum, Clock clock, AppProperties props) {
        this.cards = cards;
        this.curriculum = curriculum;
        this.clock = clock;
        this.zone = props.timeZone();
    }

    @Transactional
    public long create(String courseId, String front, String back) {
        Schedule newCardSchedule = Schedule.fresh(clock.instant());
        return cards.insert(courseIdOrNull(courseId), front.strip(), back.strip(), newCardSchedule);
    }

    /**
     * Adds a card made from something else in the app, such as a missed quiz question, unless a
     * card with the same {@code sourceKey} already exists. Returns true when a card was added.
     */
    @Transactional
    public boolean addCardOnce(String courseId, String sourceKey, String front, String back) {
        Schedule newCardSchedule = Schedule.fresh(clock.instant());
        return cards.insertIfNewSource(
                courseIdOrNull(courseId), sourceKey, front.strip(), back.strip(), newCardSchedule);
    }

    @Transactional
    public void update(long id, String courseId, String front, String back) {
        cards.updateContent(id, courseIdOrNull(courseId), front.strip(), back.strip());
    }

    /** Deletes a card. Returns false when there was no card with that id. */
    @Transactional
    public boolean delete(long id) {
        return cards.delete(id);
    }

    @Transactional(readOnly = true)
    public Optional<Flashcard> find(long id) {
        return cards.findById(id);
    }

    /** Every card, newest first. A null {@code courseId} means cards from every course. */
    @Transactional(readOnly = true)
    public List<Flashcard> cards(String courseId) {
        return cards.findAll(courseId);
    }

    @Transactional(readOnly = true)
    public int cardCount() {
        return cards.countAll();
    }

    @Transactional(readOnly = true)
    public int cardCountForCourse(String courseId) {
        return cards.countByCourse(courseId);
    }

    @Transactional(readOnly = true)
    public Optional<Flashcard> nextDue() {
        return cards.findNextDue(clock.instant());
    }

    @Transactional(readOnly = true)
    public int dueNow() {
        return cards.countDue(clock.instant());
    }

    /** Records a rating and reschedules the card. */
    @Transactional
    public Schedule rate(Flashcard card, Rating rating) {
        Instant now = clock.instant();
        Schedule next = scheduler.review(card.schedule(), rating, now);

        cards.updateSchedule(card.id(), next);
        cards.logReview(card.id(), rating, now, next);

        return next;
    }

    /** What each rating button would do, as short text like "10m" or "4d" (without fuzz). */
    public Map<Rating, String> intervalPreview(Flashcard card) {
        Instant now = clock.instant();
        Map<Rating, String> labels = new EnumMap<>(Rating.class);

        for (Rating rating : Rating.values()) {
            Schedule ifRated = previewScheduler.review(card.schedule(), rating, now);
            Duration untilDue = Duration.between(now, ifRated.due());
            labels.put(rating, shortDuration(untilDue));
        }

        return labels;
    }

    /** Review counts for today and the next {@code days - 1} days, in the user's time zone. */
    @Transactional(readOnly = true)
    public ReviewCalendar calendar(int days) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        Instant end = today.plusDays(days).atStartOfDay(zone).toInstant();

        int[] countsByDay = new int[days];
        for (Instant due : cards.dueTimesBefore(end)) {
            LocalDate dueDay = due.atZone(zone).toLocalDate();
            long daysFromToday = dueDay.toEpochDay() - today.toEpochDay();

            // Overdue cards count towards today.
            int dayIndex = (int) Math.max(0, daysFromToday);
            countsByDay[dayIndex]++;
        }

        List<DayCount> dayCounts = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            dayCounts.add(new DayCount(today.plusDays(i), countsByDay[i]));
        }

        return new ReviewCalendar(dayCounts);
    }

    static String shortDuration(Duration duration) {
        long minutes = Math.max(1, Math.round(duration.toSeconds() / 60.0));
        if (minutes < 60) {
            return minutes + "m";
        }

        long hours = Math.round(minutes / 60.0);
        if (hours < 24) {
            return hours + "h";
        }

        long days = Math.round(hours / 24.0);
        if (days < 31) {
            return days + "d";
        }

        if (days < 365) {
            return Math.round(days / 30.4) + "mo";
        }

        return String.format("%.1fy", days / 365.0);
    }

    /**
     * Checks a course id from a form. Returns null for "no course", because the card's
     * course_id column is nullable; throws for an id that isn't in the curriculum.
     */
    private String courseIdOrNull(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            return null;
        }

        Course course = curriculum
                .course(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown course " + courseId));
        return course.id();
    }

    /** Number of reviews due on one day of the calendar strip. Day 0 includes overdue cards. */
    public record DayCount(LocalDate date, int count) {}

    /** Reviews due per day, for the bar strip. */
    public record ReviewCalendar(List<DayCount> days) {

        private static final int MIN_BAR_HEIGHT = 3;
        private static final int MAX_BAR_HEIGHT = 70;

        public int max() {
            return days.stream().mapToInt(DayCount::count).max().orElse(0);
        }

        public int total() {
            return days.stream().mapToInt(DayCount::count).sum();
        }

        /** Bar height in pixels: at least 3, at most 70. */
        public int barHeight(DayCount day) {
            int busiestDayCount = max();
            if (busiestDayCount == 0) {
                return MIN_BAR_HEIGHT;
            }

            int heightRange = MAX_BAR_HEIGHT - MIN_BAR_HEIGHT;
            double scaledHeight = (double) heightRange * day.count() / busiestDayCount;
            return MIN_BAR_HEIGHT + (int) Math.round(scaledHeight);
        }
    }
}
