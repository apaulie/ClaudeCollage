package app.learning.project;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes fenced code blocks out of the in-app guide's replies before AP sees them.
 *
 * <p>The guide's instructions already say it never writes code. This is the hard lock behind
 * those instructions for the chat on the project page: whatever the model sends, a block
 * between ``` or ~~~ fences never reaches the page or the saved conversation. Code inside a
 * single pair of backticks, such as a command name, is left alone.
 */
final class CodeBlockFilter {

    static final String REMOVED_NOTE = "*(The guide's reply had a block of code here, and the app took it out: "
            + "this guide doesn't write code for your projects. Ask it for a hint instead.)*";

    /** A line that opens or closes a fence: up to three spaces, then ``` or ~~~ (or longer). */
    private static final Pattern FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,})");

    private CodeBlockFilter() {}

    static String removeCodeBlocks(String reply) {
        List<String> keptLines = new ArrayList<>();
        String openFence = "";

        for (String line : reply.split("\n", -1)) {
            Matcher fence = FENCE.matcher(line);
            boolean insideBlock = !openFence.isEmpty();

            if (!insideBlock && fence.find()) {
                openFence = fence.group(1);
                keptLines.add(REMOVED_NOTE);
                continue;
            }

            if (insideBlock) {
                boolean closesBlock = fence.find() && closes(openFence, fence.group(1), line);
                if (closesBlock) {
                    openFence = "";
                }

                continue;
            }

            keptLines.add(line);
        }

        return String.join("\n", keptLines);
    }

    static boolean hasCodeBlock(String reply) {
        return !removeCodeBlocks(reply).equals(reply);
    }

    /** A closing fence uses the same character, is at least as long, and has nothing after it. */
    private static boolean closes(String openFence, String candidate, String line) {
        boolean sameCharacter = candidate.charAt(0) == openFence.charAt(0);
        boolean longEnough = candidate.length() >= openFence.length();
        boolean nothingAfter = line.strip().length() == candidate.length();
        return sameCharacter && longEnough && nothingAfter;
    }
}
