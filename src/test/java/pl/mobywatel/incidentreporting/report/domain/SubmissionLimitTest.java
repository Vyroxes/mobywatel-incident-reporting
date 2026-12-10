package pl.mobywatel.incidentreporting.report.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import pl.mobywatel.incidentreporting.shared.domain.DomainException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SubmissionLimitTest {

    private static final String USER = "user-hash-1";
    private static final String OTHER_USER = "user-hash-2";
    private static final int LIMIT = 3;
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T07:00:00Z"), ZoneOffset.UTC);

    @Test
    void refusesTheSubmissionOverTheLimit() {
        // given
        var limit = new SubmissionLimit(LIMIT, Duration.ofHours(1), CLOCK);
        IntStream.range(0, LIMIT).forEach(i -> limit.register(USER));

        // when / then
        assertThatThrownBy(() -> limit.register(USER))
                .isInstanceOf(DomainException.class)
                .hasMessage("report.rate-limited");
    }

    @Test
    void otherUsersAreNotAffected() {
        // given
        var limit = new SubmissionLimit(LIMIT, Duration.ofHours(1), CLOCK);
        IntStream.range(0, LIMIT).forEach(i -> limit.register(USER));

        // when / then
        assertThatCode(() -> limit.register(OTHER_USER)).doesNotThrowAnyException();
    }
}