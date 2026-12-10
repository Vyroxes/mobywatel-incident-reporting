package pl.mobywatel.incidentreporting.institution.application;

import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionLookup;
import java.util.Optional;

public interface InstitutionFacade {

    Optional<Institution> resolve(InstitutionLookup lookup);

    void importDirectory();

    void reloadFile();

    void loadDirectorySnapshot();

    boolean hasDirectoryImport();
}