package pl.mobywatel.incidentreporting.report.domain;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.tooManyRequests;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SubmissionLimit {

    private static final String LIMITED_KEY = "report.rate-limited";
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int limit;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> submissions = new ConcurrentHashMap<>();

    public void register(String userIdHash) {
        var now = Instant.now(clock);
        var cutoff = now.minus(window);
        removeInactiveUsers(cutoff);
        register(submissions.computeIfAbsent(userIdHash, ignored -> new ArrayDeque<>()), now, cutoff);
    }

    private void removeInactiveUsers(Instant cutoff) {
        if (submissions.size() > CLEANUP_THRESHOLD) {
            submissions.values().removeIf(userSubmissions -> isExpired(userSubmissions, cutoff));
        }
    }

    private void register(Deque<Instant> userSubmissions, Instant now, Instant cutoff) {
        synchronized (userSubmissions) {
            userSubmissions.removeIf(submittedAt -> submittedAt.isBefore(cutoff));
            requireBelowLimit(userSubmissions);
            userSubmissions.addLast(now);
        }
    }

    private void requireBelowLimit(Deque<Instant> userSubmissions) {
        if (userSubmissions.size() >= limit) {
            throw tooManyRequests(LIMITED_KEY);
        }
    }

    private static boolean isExpired(Deque<Instant> userSubmissions, Instant cutoff) {
        synchronized (userSubmissions) {
            return userSubmissions.isEmpty() || userSubmissions.peekLast().isBefore(cutoff);
        }
    }
}