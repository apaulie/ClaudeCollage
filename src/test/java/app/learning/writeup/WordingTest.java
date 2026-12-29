package app.learning.writeup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class WordingTest {

    @Test
    void sentenceAddsACapitalAndAFullStop() {
        assertThat(Wording.sentence("tools go missing for weeks")).isEqualTo("Tools go missing for weeks.");
        assertThat(Wording.sentence("Is it overdue?")).isEqualTo("Is it overdue?");
        assertThat(Wording.sentence("   ")).isEmpty();
    }

    @Test
    void commonFirstWordsAreLowercasedButNamesAreNot() {
        assertThat(Wording.lowercaseStart("The tests passed.")).isEqualTo("the tests passed.");
        assertThat(Wording.lowercaseStart("Spring Boot made it easy.")).isEqualTo("Spring Boot made it easy.");
        assertThat(Wording.lowercaseStart("I fixed it.")).isEqualTo("I fixed it.");
        assertThat(Wording.lowercaseStart("JPA wrote the query.")).isEqualTo("JPA wrote the query.");
    }

    @Test
    void linkingWordsOnlyGoInFrontWhenTheyReadRight() {
        assertThat(Wording.linked("Also, ", "the tests ran fast")).isEqualTo("Also, the tests ran fast.");
        assertThat(Wording.linked("To get past it, ", "I fixed the name"))
                .isEqualTo("To get past it, I fixed the name.");
        assertThat(Wording.linked("Also, ", "Docker made setup easy")).isEqualTo("Docker made setup easy.");
        assertThat(Wording.linked("Also, ", "")).isEmpty();
    }

    @Test
    void listsJoinWithoutAnOxfordComma() {
        assertThat(Wording.joinWithAnd(List.of("add", "remove", "move"))).isEqualTo("add, remove and move");
        assertThat(Wording.joinWithAnd(List.of("one"))).isEqualTo("one");
        assertThat(Wording.joinWithSemicolons(List.of("Git, to branch", "SQL, to join")))
                .isEqualTo("Git, to branch; and SQL, to join");
    }

    @Test
    void hoursDropATrailingZero() {
        assertThat(Wording.hours(2.0)).isEqualTo("2");
        assertThat(Wording.hours(1.5)).isEqualTo("1.5");
    }
}
