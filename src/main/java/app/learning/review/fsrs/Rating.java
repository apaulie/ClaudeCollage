package app.learning.review.fsrs;

/** How well a card was remembered. The numbers match FSRS (1 = Again ... 4 = Easy). */
public enum Rating {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy");

    private final int value;
    private final String label;

    Rating(int value, String label) {
        this.value = value;
        this.label = label;
    }

    public int value() {
        return value;
    }

    public String label() {
        return label;
    }

    public static Rating of(int value) {
        for (Rating rating : values()) {
            if (rating.value == value) {
                return rating;
            }
        }
        throw new IllegalArgumentException("Rating must be 1 to 4, got " + value);
    }
}
