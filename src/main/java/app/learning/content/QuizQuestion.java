package app.learning.content;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One quiz question. Choice and multi questions use {@code choices} and {@code answer}
 * (indexes into {@code choices}, counting from 0); short questions use {@code accept}.
 * The lists a question doesn't use are empty.
 */
public record QuizQuestion(
        String id,
        QuestionKind kind,
        String prompt,
        List<String> choices,
        Set<Integer> answer,
        List<String> accept,
        String explain) {

    public QuizQuestion {
        choices = List.copyOf(choices);
        answer = Set.copyOf(answer);
        accept = List.copyOf(accept);
    }

    /**
     * Grades what was sent for this question. For choice and multi questions the values are
     * choice indexes as text; for a short question it is the typed answer. Anything that
     * can't be read counts as wrong.
     */
    public boolean isCorrect(List<String> submittedValues) {
        if (kind == QuestionKind.SHORT) {
            return isAcceptedShortAnswer(submittedValues);
        }

        Set<Integer> pickedChoices = new HashSet<>();
        for (String value : submittedValues) {
            try {
                pickedChoices.add(Integer.parseInt(value.strip()));
            } catch (NumberFormatException notANumber) {
                return false;
            }
        }

        return pickedChoices.equals(answer);
    }

    /** The right answer in words, for the results page and the review card. */
    public String correctAnswerText() {
        if (kind == QuestionKind.SHORT) {
            return accept.get(0);
        }

        List<String> rightChoices = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            if (answer.contains(i)) {
                rightChoices.add(choices.get(i));
            }
        }

        return String.join("; ", rightChoices);
    }

    public boolean isChoiceCorrect(int index) {
        return answer.contains(index);
    }

    private boolean isAcceptedShortAnswer(List<String> submittedValues) {
        if (submittedValues.isEmpty()) {
            return false;
        }

        String typedAnswer = normalize(submittedValues.get(0));
        if (typedAnswer.isEmpty()) {
            return false;
        }

        return accept.stream().map(QuizQuestion::normalize).anyMatch(typedAnswer::equals);
    }

    /** Lower case, no surrounding spaces or backticks, and runs of spaces squeezed to one. */
    static String normalize(String text) {
        String trimmed = text.strip();

        boolean wrappedInBackticks = trimmed.length() >= 2 && trimmed.startsWith("`") && trimmed.endsWith("`");
        if (wrappedInBackticks) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).strip();
        }

        return trimmed.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
