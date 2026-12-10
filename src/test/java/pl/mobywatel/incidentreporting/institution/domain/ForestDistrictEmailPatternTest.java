package pl.mobywatel.incidentreporting.institution.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ForestDistrictEmailPatternTest {

    @Test
    void buildsTheLasyGovPlAddressFromDistrictAndRegionNames() {
        // given
        var key = InstitutionKey.of(InstitutionKind.FOREST_DISTRICT, "16-15");

        // when
        var draft = ForestDistrictEmailPattern.draftFor(key, "Suchedniów", "Radom");

        // then
        assertThat(draft).hasValueSatisfying(value -> assertThat(value.email())
                .isEqualTo("suchedniow@radom.lasy.gov.pl"));
    }

    @Test
    void stripsPolishLettersIncludingL() {
        // when
        var slug = ForestDistrictEmailPattern.slug("Nadleśnictwo Łagów");

        // then
        assertThat(slug).isEqualTo("lagow");
    }
}