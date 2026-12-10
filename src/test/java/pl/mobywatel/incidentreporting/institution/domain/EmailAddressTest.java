package pl.mobywatel.incidentreporting.institution.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmailAddressTest {

    @Test
    void takesTheFirstValidAddressWhenTheDirectoryListsSeveral() {
        // when
        var email = EmailAddress.normalized("Sekretariat@Blizyn.pl\nugblizyn@wp.pl");

        // then
        assertThat(email).contains("sekretariat@blizyn.pl");
    }

    @Test
    void skipsGarbageBeforeAValidAddress() {
        // when
        var email = EmailAddress.normalized("brak; urzad@gmina.pl");

        // then
        assertThat(email).contains("urzad@gmina.pl");
    }
}