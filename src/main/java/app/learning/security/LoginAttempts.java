package app.learning.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Locks sign-in for a username for 15 minutes after 5 wrong passwords in 15 minutes.
 * Kept in memory: a restart clears it, which is fine for a one-person app on a VPN.
 */
@Component
public class LoginAttempts {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    public boolean isLocked(String username) {
        Deque<Instant> times = failures.get(key(username));

        // No entry means no failed attempts yet.
        if (times == null) {
            return false;
        }

        synchronized (times) {
            prune(times);
            return times.size() >= MAX_FAILURES;
        }
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        String username = key(event.getAuthentication().getName());
        Deque<Instant> times = failures.computeIfAbsent(username, newUsername -> new ArrayDeque<>());

        synchronized (times) {
            prune(times);
            times.addLast(clock.instant());
        }
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        failures.remove(key(event.getAuthentication().getName()));
    }

    /** Forgets all failed attempts. */
    public void reset() {
        failures.clear();
    }

    private void prune(Deque<Instant> times) {
        Instant cutoff = clock.instant().minus(WINDOW);
        while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
            times.removeFirst();
        }
    }

    private static String key(String username) {
        // The sign-in form can post no username at all.
        if (username == null) {
            return "";
        }

        return username.strip().toLowerCase();
    }
}
