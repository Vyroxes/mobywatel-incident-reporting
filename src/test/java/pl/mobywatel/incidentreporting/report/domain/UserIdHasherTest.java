package pl.mobywatel.incidentreporting.report.domain;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import pl.mobywatel.incidentreporting.shared.domain.DomainException;
import org.junit.jupiter.api.Test;

class UserIdHasherTest {

    private static final String MOBYWATEL = "mobywatel-backend";
    private static final String OTHER_CLIENT = "other-client";
    private static final String PSEUDONYM = "pairwise-7f3c2a91";

    private final UserIdHasher hasher = new UserIdHasher("pepper-of-at-least-32-characters-long!".getBytes(UTF_8));

    @Test
    void sameUserOfTheSameClientGetsTheSameHash() {
        // when
        var first = hasher.hash(UserRef.of(MOBYWATEL, PSEUDONYM));
        var second = hasher.hash(UserRef.of(MOBYWATEL, PSEUDONYM));

        // then
        assertThat(first).isEqualTo(second);
    }

    @Test
    void samePseudonymFromAnotherClientIsAnotherUser() {
        // when
        var mobywatel = hasher.hash(UserRef.of(MOBYWATEL, PSEUDONYM));
        var other = hasher.hash(UserRef.of(OTHER_CLIENT, PSEUDONYM));

        // then
        assertThat(mobywatel).isNotEqualTo(other);
    }

    @Test
    void hashDoesNotContainThePseudonym() {
        // when
        var hash = hasher.hash(UserRef.of(MOBYWATEL, PSEUDONYM));

        // then
        assertThat(hash).doesNotContain(PSEUDONYM).hasSize(64);
    }

    @Test
    void rejectsSomethingThatLooksLikeFreeText() {
        // when / then
        assertThatThrownBy(() -> UserRef.of(MOBYWATEL, "Jan Kowalski <jan@example.com>"))
                .isInstanceOf(DomainException.class)
                .hasMessage("report.user-id.invalid");
    }
}