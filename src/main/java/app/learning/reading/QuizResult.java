package app.learning.reading;

import java.util.List;

/** A graded quiz. */
public record QuizResult(List<QuestionResult> questions, int rightAnswersToPass, int cardsAdded) {

    public QuizResult {
        questions = List.copyOf(questions);
    }

    public int correctCount() {
        return (int) questions.stream().filter(QuestionResult::correct).count();
    }

    public int questionCount() {
        return questions.size();
    }

    public boolean passed() {
        return correctCount() >= rightAnswersToPass;
    }

    public int percent() {
        return (int) Math.floor(100.0 * correctCount() / questionCount());
    }
}
