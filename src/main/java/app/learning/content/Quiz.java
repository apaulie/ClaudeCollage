package app.learning.content;

import java.util.List;
import java.util.Optional;

/** The questions at the end of a reading, and the score that counts as a pass. */
public record Quiz(int passPercent, List<QuizQuestion> questions) {

    public static final int DEFAULT_PASS_PERCENT = 80;

    public Quiz {
        questions = List.copyOf(questions);
    }

    public Optional<QuizQuestion> question(String id) {
        return questions.stream().filter(question -> question.id().equals(id)).findFirst();
    }

    /** Right answers needed to pass, rounded up: 8 of 10 at 80%, 7 of 9 at 80%. */
    public int rightAnswersToPass() {
        return (int) Math.ceil(questions.size() * passPercent / 100.0);
    }
}
