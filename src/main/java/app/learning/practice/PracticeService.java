package app.learning.practice;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.AppProperties;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;

@Service
public class PracticeService {

    private final PracticeRepository entries;
    private final Curriculum curriculum;
    private final Clock clock;
    private final AppProperties props;

    public PracticeService(PracticeRepository entries, Curriculum curriculum, Clock clock, AppProperties props) {
        this.entries = entries;
        this.curriculum = curriculum;
        this.clock = clock;
        this.props = props;
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(props.timeZone()));
    }

    @Transactional
    public long create(PracticeForm form) {
        return entries.insert(form, courseIdOrNull(form.getCourseId()));
    }

    @Transactional
    public boolean update(long id, PracticeForm form) {
        return entries.update(id, form, courseIdOrNull(form.getCourseId()));
    }

    @Transactional
    public boolean delete(long id) {
        return entries.delete(id);
    }

    @Transactional(readOnly = true)
    public Optional<PracticeEntry> find(long id) {
        return entries.findById(id);
    }

    @Transactional(readOnly = true)
    public List<PracticeEntry> recent(String courseId, int limit) {
        return entries.findRecent(courseId, limit);
    }

    /** Minutes logged this week, Monday to Sunday. */
    @Transactional(readOnly = true)
    public int minutesThisWeek() {
        LocalDate monday = today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return entries.minutesBetween(monday, monday.plusDays(6));
    }

    @Transactional(readOnly = true)
    public int minutesForCourse(String courseId) {
        return entries.minutesForCourse(courseId);
    }

    /**
     * Checks a course id from a form. Returns null for "no course", because the entry's
     * course_id column is nullable; throws for an id that isn't in the curriculum.
     */
    String courseIdOrNull(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            return null;
        }

        Course course = curriculum
                .course(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown course " + courseId));
        return course.id();
    }
}
