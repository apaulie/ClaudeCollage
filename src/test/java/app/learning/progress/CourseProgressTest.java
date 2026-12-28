package app.learning.progress;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import app.learning.curriculum.Course;
import app.learning.curriculum.Credit;
import app.learning.curriculum.Lesson;

class CourseProgressTest {

    private final Course course = new Course(
            "c",
            1,
            1,
            "C",
            "",
            3,
            "Build it",
            List.of(),
            false,
            List.of(new Lesson(1, "Week 1"), new Lesson(2, "Week 2"), new Lesson(3, "Week 3")),
            Credit.NONE);

    @Test
    void notStartedInProgressAndDone() {
        assertThat(new CourseProgress(course, Set.of(), false).status()).isEqualTo(CourseStatus.NOT_STARTED);

        CourseProgress some = new CourseProgress(course, Set.of(1, 2), false);
        assertThat(some.status()).isEqualTo(CourseStatus.IN_PROGRESS);
        assertThat(some.percent()).isEqualTo(50);
        assertThat(some.nextLesson().index()).isEqualTo(3);

        CourseProgress lessonsOnly = new CourseProgress(course, Set.of(1, 2, 3), false);
        assertThat(lessonsOnly.status()).isEqualTo(CourseStatus.IN_PROGRESS);
        assertThat(lessonsOnly.nextLesson()).isNull();

        assertThat(new CourseProgress(course, Set.of(1, 2, 3), true).status()).isEqualTo(CourseStatus.DONE);
    }

    @Test
    void ignoresLessonsThatNoLongerExist() {
        CourseProgress progress = new CourseProgress(course, Set.of(1, 2, 3, 99), true);
        assertThat(progress.done()).isEqualTo(4);
        assertThat(progress.percent()).isEqualTo(100);
    }

    @Test
    void creditedItemsCountAsDone() {
        Course credited = new Course(
                "c",
                1,
                1,
                "C",
                "",
                3,
                "Build it",
                List.of(),
                false,
                course.lessons(),
                new Credit("", "Built it at work", "", Map.of(1, "Did it before")));

        CourseProgress progress = new CourseProgress(credited, Set.of(2), false);

        assertThat(progress.isLessonDone(1)).isTrue();
        assertThat(progress.projectDone()).isTrue();
        assertThat(progress.done()).isEqualTo(3);
        assertThat(progress.nextLesson().index()).isEqualTo(3);
    }
}
