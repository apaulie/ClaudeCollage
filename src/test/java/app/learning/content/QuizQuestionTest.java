package app.learning.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class QuizQuestionTest {

    private final QuizQuestion choice =
            new QuizQuestion("pick", QuestionKind.CHOICE, "P", List.of("a", "b", "c"), Set.of(1), List.of(), "E");

    private final QuizQuestion multi =
            new QuizQuestion("tick", QuestionKind.MULTI, "P", List.of("a", "b", "c"), Set.of(0, 2), List.of(), "E");

    private final QuizQuestion shortAnswer = new QuizQuestion(
            "type", QuestionKind.SHORT, "P", List.of(), Set.of(), List.of("wc -l notes.txt", "wc -l < notes.txt"), "E");

    @Test
    void choiceNeedsTheOneRightPick() {
        assertThat(choice.isCorrect(List.of("1"))).isTrue();
        assertThat(choice.isCorrect(List.of("0"))).isFalse();
        assertThat(choice.isCorrect(List.of())).isFalse();
        assertThat(choice.isCorrect(List.of("one"))).isFalse();
    }

    @Test
    void multiNeedsExactlyTheRightSet() {
        assertThat(multi.isCorrect(List.of("2", "0"))).isTrue();
        assertThat(multi.isCorrect(List.of("0"))).isFalse();
        assertThat(multi.isCorrect(List.of("0", "1", "2"))).isFalse();
    }

    @Test
    void shortAnswersIgnoreCaseExtraSpacesAndBackticks() {
        assertThat(shortAnswer.isCorrect(List.of("  WC  -l   notes.txt "))).isTrue();
        assertThat(shortAnswer.isCorrect(List.of("`wc -l < notes.txt`"))).isTrue();
        assertThat(shortAnswer.isCorrect(List.of("wc notes.txt"))).isFalse();
        assertThat(shortAnswer.isCorrect(List.of(""))).isFalse();
    }

    @Test
    void correctAnswerTextNamesTheRightChoices() {
        assertThat(multi.correctAnswerText()).isEqualTo("a; c");
        assertThat(shortAnswer.correctAnswerText()).isEqualTo("wc -l notes.txt");
    }
}
