package blackcloud.backend.institution.infrastructure;

import blackcloud.backend.institution.domain.InstitutionDraft;
import java.util.List;

public interface InstitutionDirectoryPort {

    List<InstitutionDraft> download();
}
