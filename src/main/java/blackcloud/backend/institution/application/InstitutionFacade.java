package blackcloud.backend.institution.application;

import blackcloud.backend.institution.domain.Institution;
import blackcloud.backend.institution.domain.InstitutionLookup;
import java.util.Optional;

public interface InstitutionFacade {

    Optional<Institution> resolve(InstitutionLookup lookup);

    void importDirectory();

    void reloadFile();

    void loadDirectorySnapshot();

    boolean hasDirectoryImport();
}
