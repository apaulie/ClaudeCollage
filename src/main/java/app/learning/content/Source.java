package app.learning.content;

/** A course, book or lecture that a reading draws on, named so you can find it later. */
public record Source(String name, String note) {

    public boolean hasNote() {
        return note != null && !note.isBlank();
    }
}
