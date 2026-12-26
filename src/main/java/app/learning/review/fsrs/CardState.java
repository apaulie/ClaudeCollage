package app.learning.review.fsrs;

public enum CardState {
    LEARNING(1),
    REVIEW(2),
    RELEARNING(3);

    private final int value;

    CardState(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }

    public static CardState of(int value) {
        for (CardState s : values()) {
            if (s.value == value) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown card state " + value);
    }
}
