package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class YamlInstitutionFileAdapterTest {

    private static final List<String> VOIVODESHIPS = List.of("02", "04", "06", "08", "10", "12", "14", "16", "18",
            "20", "22", "24", "26", "28", "30", "32");

    private final YamlInstitutionFileAdapter adapter = new YamlInstitutionFileAdapter(
            new InstitutionFileProperties(Path.of("config/institutions.yaml"), Path.of("config/jst.yaml")));

    @Test
    void directorySnapshotIsLoadedAsTheDirectoryImport() {
        // when
        var drafts = adapter.readDirectorySnapshot();

        // then
        assertThat(drafts).extracting(InstitutionDraft::source).containsOnly(InstitutionSource.JST_IMPORT);
    }

    @Test
    void directorySnapshotHasTheOfficeOfEveryVoivodeship() {
        // when
        var drafts = adapter.readDirectorySnapshot();

        // then
        assertThat(drafts).extracting(InstitutionDraft::key)
                .containsAll(keys(InstitutionKind.VOIVODESHIP, "%s"));
    }

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("regionalServices")
    void institutionsFileHasTheServiceInEveryVoivodeship(String description, InstitutionKind kind,
            String areaKeyFormat) {
        // when
        var drafts = adapter.read();

        // then
        assertThat(drafts).extracting(InstitutionDraft::key).containsAll(keys(kind, areaKeyFormat));
    }

    static Stream<Arguments> regionalServices() {
        return Stream.of(
                arguments("environmental inspectorate", InstitutionKind.ENV_INSPECTORATE, voivodeshipCode()),
                arguments("regional environmental directorate", InstitutionKind.REGIONAL_ENV_DIRECTORATE,
                        voivodeshipCode()),
                arguments("water authority", InstitutionKind.WATER_AUTHORITY, voivodeshipCode()),
                arguments("landscape parks authority", InstitutionKind.LANDSCAPE_PARKS_AUTHORITY, voivodeshipCode()),
                arguments("national road authority", InstitutionKind.ROAD_AUTHORITY, roadKey("NATIONAL")),
                arguments("voivodeship road authority", InstitutionKind.ROAD_AUTHORITY, roadKey("VOIVODESHIP"))
        );
    }

    private static List<InstitutionKey> keys(InstitutionKind kind, String areaKeyFormat) {
        return VOIVODESHIPS.stream().map(code -> InstitutionKey.of(kind, areaKeyFormat.formatted(code))).toList();
    }

    private static String voivodeshipCode() {
        return "%s";
    }

    private static String roadKey(String roadCategory) {
        return roadCategory + ":%s";
    }
}