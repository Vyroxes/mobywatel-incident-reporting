package blackcloud.backend.institution.infrastructure.file;

import blackcloud.backend.institution.domain.InstitutionDraft;
import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.institution.domain.InstitutionSource;

record InstitutionFileEntry(InstitutionKind kind, String areaKey, String name, String email, String electronicAddress) {

    boolean hasKey() {
        return kind != null && areaKey != null;
    }

    InstitutionDraft toDraft(InstitutionSource source) {
        return new InstitutionDraft(InstitutionKey.of(kind, areaKey), name, email, electronicAddress, source);
    }
}
