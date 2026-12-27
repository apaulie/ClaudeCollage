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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.AppProperties;
import app.learning.curriculum.Curriculum;
import app.learning.review.fsrs.FsrsScheduler;
import app.learning.review.fsrs.Rating;
import app.learning.review.fsrs.Schedule;

@Service
public class ReviewService {

    /** Number of reviews due on one day of the calendar strip. Day 0 includes overdue cards. */
    public record DayCount(LocalDate date, int count) {}

    /** Reviews due per day, for the bar strip. */
    public record ReviewCalendar(List<DayCount> days) {
        public int max() {
            return days.stream().mapToInt(DayCount::count).max().orElse(0);
        }

        public int total() {
            return days.stream().mapToInt(DayCount::count).sum();
        }

        /** Bar height in pixels: at least 3, at most 70. */
        public int barHeight(DayCount day) {
            int max = max();
            return max == 0 ? 3 : 3 + (int) Math.round(67.0 * day.count() / max);
        }
    }

    private final FlashcardRepository cards;
    private final Curriculum curriculum;
    private final Clock clock;
    private final ZoneId zone;
    private final FsrsScheduler scheduler =
            FsrsScheduler.withDefaults(new java.util.Random()); // java.util.Random is thread-safe and in java.base
    private final FsrsScheduler preview = FsrsScheduler.withDefaults(null);

    public ReviewService(FlashcardRepository cards, Curriculum curriculum, Clock clock, AppProperties props) {
        this.cards = cards;
        this.curriculum = curriculum;
        this.clock = clock;
        this.zone = props.timeZone();
    }

    @Transactional
    public long create(String courseId, String front, String back) {
        return cards.insert(courseIdOrNull(courseId), front.strip(), back.strip(), Schedule.fresh(clock.instant()));
    }

    @Transactional
    public void update(long id, String courseId, String front, String back) {
        cards.updateContent(id, courseIdOrNull(courseId), front.strip(), back.strip());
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
        Map<Rating, String> result = new EnumMap<>(Rating.class);
        for (Rating r : Rating.values()) {
            result.put(
                    r,
                    shortDuration(Duration.between(
                            now, preview.review(card.schedule(), r, now).due())));
        }
        return result;
    }

    /** Review counts for today and the next {@code days - 1} days, in the user's time zone. */
    @Transactional(readOnly = true)
    public ReviewCalendar calendar(int days) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        Instant end = today.plusDays(days).atStartOfDay(zone).toInstant();
        int[] counts = new int[days];
        for (Instant due : cards.dueTimesBefore(end)) {
            LocalDate day = due.atZone(zone).toLocalDate();
            int index = (int) Math.max(0, day.toEpochDay() - today.toEpochDay());
            counts[index]++;
        }
        List<DayCount> result = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            result.add(new DayCount(today.plusDays(i), counts[i]));
        }
        return new ReviewCalendar(result);
    }

    static String shortDuration(Duration d) {
        long minutes = Math.max(1, Math.round(d.toSeconds() / 60.0));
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

    private String courseIdOrNull(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            return null;
        }
        return curriculum
                .course(courseId)
                .map(c -> c.id())
                .orElseThrow(() -> new IllegalArgumentException("Unknown course " + courseId));
    }
}
