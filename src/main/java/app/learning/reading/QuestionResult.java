package app.learning.reading;

import java.util.List;

import app.learning.content.QuizQuestion;

/** How one question went: what was sent and whether it was right. */
public record QuestionResult(QuizQuestion question, List<String> submittedValues, boolean correct) {

    public QuestionResult {
        submittedValues = List.copyOf(submittedValues);
    }

    /** True when this choice (by index) was picked, so the results can show it ticked. */
    public boolean picked(int choiceIndex) {
        return submittedValues.contains(String.valueOf(choiceIndex));
    }

    /** What was typed for a short question, or an empty string. */
    public String typedAnswer() {
        if (submittedValues.isEmpty()) {
            return "";
        }

        return submittedValues.get(0);
    }
}
