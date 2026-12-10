package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.FILE;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.JST_IMPORT;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionFilePort;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.yaml.YAMLMapper;

@Slf4j
@Component
@RequiredArgsConstructor
class YamlInstitutionFileAdapter implements InstitutionFilePort {

    private static final String MISSING_LOG = "Institutions file {} does not exist, skipping";
    private static final String UNREADABLE_LOG = "Institutions file {} is not valid YAML, keeping previous data: {}";
    private static final YAMLMapper YAML = YAMLMapper.builder().build();

    private final InstitutionFileProperties properties;

    @Override
    public List<InstitutionDraft> read() {
        return draftsFrom(properties.file(), FILE);
    }

    @Override
    public List<InstitutionDraft> readDirectorySnapshot() {
        return draftsFrom(properties.jstFile(), JST_IMPORT);
    }

    private static List<InstitutionDraft> draftsFrom(Path file, InstitutionSource source) {
        return Files.isRegularFile(file) ? draftsIn(file, source) : missing(file);
    }

    private static List<InstitutionDraft> draftsIn(Path file, InstitutionSource source) {
        try {
            return YAML.readValue(file.toFile(), InstitutionsFile.class).drafts(source);
        } catch (JacksonException e) {
            return unreadable(file, e);
        }
    }

    private static List<InstitutionDraft> missing(Path file) {
        log.warn(MISSING_LOG, file);
        return List.of();
    }

    private static List<InstitutionDraft> unreadable(Path file, JacksonException e) {
        log.warn(UNREADABLE_LOG, file, e.getOriginalMessage());
        return List.of();
    }
}