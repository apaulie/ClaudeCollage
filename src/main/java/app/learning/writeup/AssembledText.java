package app.learning.writeup;

/**
 * Finished text built from the answers, ready to copy.
 *
 * @param title what the text is, like "README.md"
 * @param whereItGoes where to paste it
 * @param text the text itself
 */
public record AssembledText(String title, String whereItGoes, String text) {

    public boolean isEmpty() {
        return text.isBlank();
    }

    /** How tall the box showing the text should be: tall enough for all of it, within reason. */
    public int rows() {
        int lineCount = text.split("\\R", -1).length;
        return Math.max(6, Math.min(30, lineCount + 1));
    }
}
