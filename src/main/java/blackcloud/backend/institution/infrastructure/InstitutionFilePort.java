package blackcloud.backend.institution.infrastructure;

import blackcloud.backend.institution.domain.InstitutionDraft;
import java.util.List;

public interface InstitutionFilePort {

    List<InstitutionDraft> read();

    List<InstitutionDraft> readDirectorySnapshot();
}
