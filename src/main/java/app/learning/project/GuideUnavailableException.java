package app.learning.project;

/** The guide can't answer right now: no key, the daily limit is reached, or the API failed. */
public class GuideUnavailableException extends RuntimeException {

    public GuideUnavailableException(String message) {
        super(message);
    }

    public GuideUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
