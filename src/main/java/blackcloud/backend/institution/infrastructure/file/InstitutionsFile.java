package blackcloud.backend.institution.infrastructure.file;

import blackcloud.backend.institution.domain.InstitutionDraft;
import blackcloud.backend.institution.domain.InstitutionSource;
import java.util.List;

record InstitutionsFile(List<InstitutionFileEntry> institutions) {

    List<InstitutionDraft> drafts(InstitutionSource source) {
        return institutions == null ? List.of() : institutions.stream()
                .filter(InstitutionFileEntry::hasKey)
                .map(entry -> entry.toDraft(source))
                .toList();
    }
}
