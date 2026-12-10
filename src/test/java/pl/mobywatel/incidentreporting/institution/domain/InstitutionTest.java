package pl.mobywatel.incidentreporting.institution.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.Instant;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class InstitutionTest {

    private static final InstitutionKey FOREST_DISTRICT = InstitutionKey.of(InstitutionKind.FOREST_DISTRICT, "16-15");
    private static final String NAME = "Nadleśnictwo Suchedniów";
    private static final String CURRENT_EMAIL = "suchedniow@radom.lasy.gov.pl";
    private static final String NEW_EMAIL = "nowy@radom.lasy.gov.pl";
    private static final Instant NOW = Instant.parse("2026-12-02T07:00:00Z");

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("sources")
    void newerSourceOverwritesOnlyWhenItIsNotWeaker(String description, InstitutionSource stored,
            InstitutionDraft incoming, UpsertOutcome expected) {
        // given
        var existing = Institution.create("id", draft(stored, CURRENT_EMAIL), NOW);

        // when
        var outcome = existing.outcomeOf(incoming);

        // then
        assertThat(outcome).isEqualTo(expected);
    }

    static Stream<Arguments> sources() {
        return Stream.of(
                arguments("import never overwrites the file", InstitutionSource.FILE,
                        draft(InstitutionSource.JST_IMPORT, NEW_EMAIL), skipped()),
                arguments("pattern guess never overwrites the file", InstitutionSource.FILE,
                        draft(InstitutionSource.PATTERN, NEW_EMAIL), skipped()),
                arguments("file overwrites an import", InstitutionSource.JST_IMPORT,
                        draft(InstitutionSource.FILE, NEW_EMAIL), updated()),
                arguments("file overwrites a pattern guess", InstitutionSource.PATTERN,
                        draft(InstitutionSource.FILE, CURRENT_EMAIL), updated()),
                arguments("same file entry again changes nothing", InstitutionSource.FILE,
                        draft(InstitutionSource.FILE, CURRENT_EMAIL), unchanged())
        );
    }

    private static InstitutionDraft draft(InstitutionSource source, String email) {
        return new InstitutionDraft(FOREST_DISTRICT, NAME, email, null, source);
    }

    private static UpsertOutcome skipped() {
        return UpsertOutcome.SKIPPED;
    }

    private static UpsertOutcome updated() {
        return UpsertOutcome.UPDATED;
    }

    private static UpsertOutcome unchanged() {
        return UpsertOutcome.UNCHANGED;
    }
}