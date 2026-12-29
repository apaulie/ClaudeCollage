package app.learning.writeup;

import java.time.Instant;
import java.util.Optional;

/** A finished project's write-ups: README, review and portfolio blurb. */
public record Writeup(long id, String projectName, Optional<String> courseId, Instant createdAt, Instant updatedAt) {}
