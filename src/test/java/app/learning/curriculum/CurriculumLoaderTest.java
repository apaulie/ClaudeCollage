package app.learning.curriculum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class CurriculumLoaderTest {

    private final CurriculumLoader loader = new CurriculumLoader();

    @Test
    void theRealCurriculumMatchesThePlan() {
        Curriculum curriculum =
                loader.load(getClass().getResourceAsStream("/curriculum/curriculum.yaml"), "curriculum.yaml");

        assertThat(curriculum.stages()).hasSize(5);
        assertThat(curriculum.coreCourses()).hasSize(15);
        assertThat(curriculum.optionalCourses())
                .extracting(Course::id)
                .containsExactly("calculus", "linear-algebra", "probability", "theory");
        assertThat(curriculum.coreWeeks()).isEqualTo(219);
        assertThat(curriculum.stageWeeks(1)).isEqualTo(44);
        assertThat(curriculum.stageWeeks(2)).isEqualTo(59);
        assertThat(curriculum.stageWeeks(3)).isEqualTo(56);
        assertThat(curriculum.stageWeeks(4)).isEqualTo(44);
        assertThat(curriculum.stageWeeks(5)).isEqualTo(16);
        assertThat(curriculum.coreCourses())
                .extracting(Course::number)
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15);
        assertThat(curriculum.coreCourses()).allMatch(Course::hasProject);
    }

    @Test
    void theRealCurriculumCreditsEarlierWork() {
        Curriculum curriculum =
                loader.load(getClass().getResourceAsStream("/curriculum/curriculum.yaml"), "curriculum.yaml");

        Credit tools = curriculum.course("tools").orElseThrow().credit();
        assertThat(tools.coversProject()).isTrue();
        assertThat(tools.lessons().keySet()).containsExactlyInAnyOrder(1, 4);
        assertThat(curriculum.course("os").orElseThrow().credit().coversProject())
                .isTrue();
        assertThat(curriculum.course("databases").orElseThrow().credit().coversProject())
                .isTrue();
        assertThat(curriculum.course("capstone").orElseThrow().credit().coversEverything())
                .isTrue();

        Credit networking = curriculum.course("networking").orElseThrow().credit();
        assertThat(networking.coversProject()).isFalse();
        assertThat(networking.hasProjectSoFar()).isTrue();
        assertThat(curriculum.course("dsa").orElseThrow().credit().isEmpty()).isTrue();
    }

    @Test
    void creditMustPointAtRealLessonsAndSayWhy() {
        assertThatThrownBy(() -> load("""
                stages: [{number: 1, title: One}]
                courses:
                  - id: a
                    number: 1
                    stage: 1
                    title: A
                    weeks: 2
                    credit:
                      project: "Did it"
                      lessons: {3: "Did it", 1: ""}
                """))
                .isInstanceOf(CurriculumException.class)
                .satisfies(error -> assertThat(((CurriculumException) error).problems())
                        .contains(
                                "course 'a' credits lesson 3, which it doesn't have",
                                "course 'a' credits lesson 1 without a note saying why",
                                "course 'a' credits a project, but it has none"));
    }

    @Test
    void lessonsDefaultToOnePerWeek() {
        Curriculum curriculum =
                loader.load(getClass().getResourceAsStream("/curriculum/curriculum.yaml"), "curriculum.yaml");
        Course networking = curriculum.course("networking").orElseThrow();
        assertThat(networking.lessons()).hasSize(13);
        assertThat(networking.lessons()).extracting(Lesson::title).startsWith("Week 1", "Week 2");
    }

    @Test
    void namedLessonsAreUsedWhenGiven() {
        Curriculum curriculum = load("""
                stages: [{number: 1, title: One}]
                courses:
                  - {id: a, number: 1, stage: 1, title: A, weeks: 2, lessons: [Intro, "Shell tools"]}
                """);
        assertThat(curriculum.course("a").orElseThrow().lessons())
                .extracting(Lesson::title)
                .containsExactly("Intro", "Shell tools");
    }

    @Test
    void listsEveryProblemAtOnce() {
        assertThatThrownBy(() -> load("""
                stages: [{number: 1, title: One}]
                courses:
                  - {id: a, number: 1, stage: 1, title: A, weeks: 2, prerequisites: [nope]}
                  - {id: a, number: 2, stage: 9, title: Dup, weeks: 0}
                  - {id: Bad_Id, number: 3, stage: 1, title: B, weeks: 1}
                """))
                .isInstanceOf(CurriculumException.class)
                .satisfies(error ->
                        assertThat(((CurriculumException) error).problems()).hasSizeGreaterThanOrEqualTo(4));
    }

    @Test
    void rejectsLoops() {
        assertThatThrownBy(() -> load("""
                stages: [{number: 1, title: One}]
                courses:
                  - {id: a, number: 1, stage: 1, title: A, weeks: 1, prerequisites: [b]}
                  - {id: b, number: 2, stage: 1, title: B, weeks: 1, prerequisites: [a]}
                """)).hasMessageContaining("loop");
    }

    @Test
    void rejectsPrerequisitesFromALaterStage() {
        assertThatThrownBy(() -> load("""
                stages: [{number: 1, title: One}, {number: 2, title: Two}]
                courses:
                  - {id: a, number: 1, stage: 1, title: A, weeks: 1, prerequisites: [b]}
                  - {id: b, number: 2, stage: 2, title: B, weeks: 1}
                """)).hasMessageContaining("later stage");
    }

    @Test
    void rejectsUnknownKeysSoTyposShowUp() {
        assertThatThrownBy(() -> load("""
                stages: [{number: 1, title: One}]
                courses:
                  - {id: a, number: 1, stage: 1, title: A, weeks: 1, prereqs: [b]}
                """)).isInstanceOf(CurriculumException.class);
    }

    private Curriculum load(String yaml) {
        return loader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)), "test");
    }
}
