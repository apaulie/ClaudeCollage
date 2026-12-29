package app.learning.writeup;

/** What kind of box a question gets on the page. */
public enum AnswerShape {
    /** One line of text. */
    LINE,

    /** A few sentences. */
    BOX,

    /** One item per line, like a list of features. */
    LIST,

    /** A number, like hours spent. */
    NUMBER,

    /** One pick from a few choices. */
    CHOICE
}
