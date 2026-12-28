package app.learning.content;

/** How a quiz question is answered. */
public enum QuestionKind {
    /** Pick one choice. */
    CHOICE,

    /** Tick every right choice. */
    MULTI,

    /** Type the answer. */
    SHORT
}
