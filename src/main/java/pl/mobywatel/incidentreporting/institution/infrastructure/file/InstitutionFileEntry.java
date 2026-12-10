package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;

record InstitutionFileEntry(InstitutionKind kind, String areaKey, String name, String email, String electronicAddress) {

    boolean hasKey() {
        return kind != null && areaKey != null;
    }

    InstitutionDraft toDraft(InstitutionSource source) {
        return new InstitutionDraft(InstitutionKey.of(kind, areaKey), name, email, electronicAddress, source);
    }
}