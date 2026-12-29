package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;

/** Builds Markdown one block at a time, leaving out any section that has nothing in it. */
final class MarkdownDocument {

    private final List<String> blocks = new ArrayList<>();

    void add(String block) {
        if (!block.isBlank()) {
            blocks.add(block.strip());
        }
    }

    /** A "## heading" followed by its paragraphs; skipped when every paragraph is empty. */
    void section(String heading, List<String> paragraphs) {
        List<String> filled = new ArrayList<>();

        for (String paragraph : paragraphs) {
            if (!paragraph.isBlank()) {
                filled.add(paragraph.strip());
            }
        }

        if (filled.isEmpty()) {
            return;
        }

        blocks.add("## " + heading);
        blocks.addAll(filled);
    }

    void section(String heading, String paragraph) {
        section(heading, List.of(paragraph));
    }

    /** Each item as a "- " bullet line. */
    static String bullets(List<String> items) {
        List<String> lines = new ArrayList<>();

        for (String item : items) {
            lines.add("- " + item);
        }

        return String.join("\n", lines);
    }

    @Override
    public String toString() {
        if (blocks.isEmpty()) {
            return "";
        }

        return String.join("\n\n", blocks) + "\n";
    }
}
