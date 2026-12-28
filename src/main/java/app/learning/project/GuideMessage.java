package app.learning.project;

import java.time.Instant;

/** One message in a project's conversation with the guide. */
public record GuideMessage(long id, String courseId, GuideRole role, String body, Instant createdAt) {

    public boolean fromUser() {
        return role == GuideRole.USER;
    }
}
