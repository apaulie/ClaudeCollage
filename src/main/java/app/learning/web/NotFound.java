package app.learning.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Builds the 404 error that controllers throw when a course, card or entry doesn't exist. */
public final class NotFound {

    private NotFound() {}

    public static ResponseStatusException of(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
}
