package app.learning.writeup;

/** How far along one form is, for the write-up's overview page. */
public record WriteupProgress(WriteupKind kind, int answered, int total) {

    public int percent() {
        if (total == 0) {
            return 0;
        }

        return Math.min(100, answered * 100 / total);
    }

    public boolean isDone() {
        return answered >= total;
    }
}
