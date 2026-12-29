package app.learning.writeup;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The small, predictable changes the assemblers make to the answers: a capital letter at the
 * start, a full stop at the end, and linking words like "Also," between sentences.
 *
 * <p>The words stay the user's own. A linking word is only added in front of an answer whose
 * first word is safe to lowercase ("The", "A", "My" and so on) or that starts with "I". Any
 * other first word might be a name, like "Spring" or "Docker", so that answer keeps its own
 * start and gets no linking word.
 */
public final class Wording {

    private static final Set<String> SAFE_TO_LOWERCASE = Set.of(
            "a",
            "an",
            "the",
            "my",
            "our",
            "your",
            "their",
            "its",
            "it",
            "this",
            "that",
            "these",
            "those",
            "there",
            "then",
            "some",
            "most",
            "every",
            "each",
            "all",
            "one",
            "two",
            "three",
            "no",
            "not",
            "nothing",
            "everything",
            "something",
            "we",
            "you",
            "they",
            "how",
            "what",
            "when",
            "why",
            "where",
            "getting",
            "writing",
            "using",
            "adding",
            "making",
            "building",
            "reading",
            "setting",
            "drawing",
            "testing",
            "keeping",
            "learning",
            "finding",
            "fixing",
            "planning",
            "debugging",
            "working");

    private Wording() {}

    /** Capital letter at the start, full stop at the end if there's no other ending. */
    public static String sentence(String text) {
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return "";
        }

        String capitalized = Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
        if (endsLikeASentence(capitalized)) {
            return capitalized;
        }

        return capitalized + ".";
    }

    /** Takes off a full stop, comma or semicolon at the end. Keeps "?" and "!". */
    public static String withoutFullStop(String text) {
        String trimmed = text.strip();

        while (trimmed.endsWith(".") || trimmed.endsWith(",") || trimmed.endsWith(";")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).strip();
        }

        return trimmed;
    }

    /** Lowercases the first letter, but only when the first word is a common word, never a name. */
    public static String lowercaseStart(String text) {
        String trimmed = text.strip();
        if (!startsWithCommonWord(trimmed)) {
            return trimmed;
        }

        return Character.toLowerCase(trimmed.charAt(0)) + trimmed.substring(1);
    }

    /** True when a linking word can go in front of this answer and still read right. */
    public static boolean canFollowLinkingWords(String text) {
        return startsWithI(text.strip()) || startsWithCommonWord(text.strip());
    }

    /**
     * Puts linking words like "Also, " in front of an answer, as one sentence. If the answer's
     * first word might be a name, the answer comes back as its own sentence with no linking words.
     */
    public static String linked(String linkingWords, String text) {
        String asSentence = sentence(text);
        if (asSentence.isEmpty()) {
            return "";
        }

        if (!canFollowLinkingWords(asSentence)) {
            return asSentence;
        }

        return linkingWords + lowercaseStart(asSentence);
    }

    /** Joins items the way the user writes lists: "a, b and c". */
    public static String joinWithAnd(List<String> items) {
        return joinWith(items, ", ", " and ");
    }

    /** Joins longer items that have commas of their own: "a; b; and c". */
    public static String joinWithSemicolons(List<String> items) {
        return joinWith(items, "; ", "; and ");
    }

    /** "1.5" stays "1.5", but "2.0" becomes "2". */
    public static String hours(double amount) {
        boolean isWholeNumber = amount == Math.rint(amount);
        if (isWholeNumber) {
            return String.valueOf((long) amount);
        }

        return String.valueOf(amount);
    }

    private static String joinWith(List<String> items, String separator, String lastSeparator) {
        if (items.isEmpty()) {
            return "";
        }

        if (items.size() == 1) {
            return items.get(0);
        }

        List<String> allButLast = items.subList(0, items.size() - 1);
        String last = items.get(items.size() - 1);
        return String.join(separator, allButLast) + lastSeparator + last;
    }

    private static boolean endsLikeASentence(String text) {
        return text.endsWith(".") || text.endsWith("!") || text.endsWith("?") || text.endsWith(":");
    }

    private static boolean startsWithI(String text) {
        return text.equals("I") || text.startsWith("I ") || text.startsWith("I'") || text.startsWith("I\u2019");
    }

    private static boolean startsWithCommonWord(String text) {
        String firstWord = firstWord(text);
        if (firstWord.isEmpty()) {
            return false;
        }

        boolean onlyFirstLetterIsCapital =
                firstWord.substring(1).equals(firstWord.substring(1).toLowerCase(Locale.ROOT));
        return onlyFirstLetterIsCapital && SAFE_TO_LOWERCASE.contains(firstWord.toLowerCase(Locale.ROOT));
    }

    private static String firstWord(String text) {
        int end = 0;

        while (end < text.length() && Character.isLetter(text.charAt(end))) {
            end++;
        }

        return text.substring(0, end);
    }
}
