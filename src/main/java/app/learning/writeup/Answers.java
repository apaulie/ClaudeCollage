package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** The answers saved for one form, read back the way the assemblers need them. */
public final class Answers {

    /** A bullet or number someone typed at the start of a list line, like "- ", "* " or "2. ". */
    private static final Pattern TYPED_BULLET = Pattern.compile("^\\s*(?:[-*\u2022]|\\d+[.)])\\s+");

    private final Map<String, String> answerByQuestion;

    public Answers(Map<String, String> answerByQuestion) {
        this.answerByQuestion = Map.copyOf(answerByQuestion);
    }

    public static Answers none() {
        return new Answers(Map.of());
    }

    /** The answer with spaces trimmed, or empty text if there's no answer. */
    public String text(String questionKey) {
        String answer = answerByQuestion.getOrDefault(questionKey, "");
        return answer.strip();
    }

    public boolean has(String questionKey) {
        return !text(questionKey).isEmpty();
    }

    /** The non-blank lines of a list answer, without any bullet or number typed at the start. */
    public List<String> lines(String questionKey) {
        List<String> items = new ArrayList<>();

        for (String line : text(questionKey).split("\\R")) {
            String item = TYPED_BULLET.matcher(line).replaceFirst("").strip();

            if (!item.isEmpty()) {
                items.add(item);
            }
        }

        return items;
    }

    /** The answer read as a number, if it is one. Accepts "1.5" and "1,5". */
    public Optional<Double> number(String questionKey) {
        String answer = text(questionKey).replace(',', '.');

        try {
            return Optional.of(Double.parseDouble(answer));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    public Map<String, String> asMap() {
        return answerByQuestion;
    }
}
