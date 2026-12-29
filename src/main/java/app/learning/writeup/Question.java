package app.learning.writeup;

import java.util.List;

/**
 * One question on a write-up form, with a short example under it and a word target.
 *
 * @param key the name the answer is saved under; never changes once answers exist
 * @param prompt the question itself
 * @param example a sample answer, from the tool crib tracker
 * @param wordTarget how much to write, like "15 to 25 words"; empty when it doesn't apply
 * @param shape what kind of box the answer goes in
 * @param rows how tall the box is
 * @param choices the picks for a {@link AnswerShape#CHOICE} question; empty otherwise
 */
public record Question(
        String key,
        String prompt,
        String example,
        String wordTarget,
        AnswerShape shape,
        int rows,
        List<String> choices) {

    public static Question line(String key, String prompt, String example, String wordTarget) {
        return new Question(key, prompt, example, wordTarget, AnswerShape.LINE, 1, List.of());
    }

    public static Question box(String key, String prompt, String example, String wordTarget, int rows) {
        return new Question(key, prompt, example, wordTarget, AnswerShape.BOX, rows, List.of());
    }

    public static Question list(String key, String prompt, String example, String wordTarget, int rows) {
        return new Question(key, prompt, example, wordTarget, AnswerShape.LIST, rows, List.of());
    }

    public static Question number(String key, String prompt, String example) {
        return new Question(key, prompt, example, "", AnswerShape.NUMBER, 1, List.of());
    }

    public static Question choice(String key, String prompt, List<String> choices) {
        return new Question(key, prompt, "", "", AnswerShape.CHOICE, 1, choices);
    }

    /** The id of the question's box on the page. */
    public String fieldId() {
        return "q-" + key;
    }

    /** The name the box posts its answer under. */
    public String fieldName() {
        return "q." + key;
    }

    public boolean isMultiLine() {
        return shape == AnswerShape.BOX || shape == AnswerShape.LIST;
    }

    public boolean countsWords() {
        return !wordTarget.isEmpty();
    }
}
