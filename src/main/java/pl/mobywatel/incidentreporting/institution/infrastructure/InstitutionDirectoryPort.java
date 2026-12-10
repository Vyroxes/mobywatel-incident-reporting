package pl.mobywatel.incidentreporting.institution.infrastructure;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import java.util.List;

public interface InstitutionDirectoryPort {

    List<InstitutionDraft> download();
}