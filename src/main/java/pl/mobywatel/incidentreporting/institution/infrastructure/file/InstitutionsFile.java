package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.util.List;

record InstitutionsFile(List<InstitutionFileEntry> institutions) {

    List<InstitutionDraft> drafts(InstitutionSource source) {
        return institutions == null ? List.of() : institutions.stream()
                .filter(InstitutionFileEntry::hasKey)
                .map(entry -> entry.toDraft(source))
                .toList();
    }
}