package pl.mobywatel.incidentreporting.institution.domain;

import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.UNCHECKED;
import static pl.mobywatel.incidentreporting.institution.domain.UpsertOutcome.SKIPPED;
import static pl.mobywatel.incidentreporting.institution.domain.UpsertOutcome.UNCHANGED;
import static pl.mobywatel.incidentreporting.institution.domain.UpsertOutcome.UPDATED;

import java.time.Instant;
import java.util.Objects;

public record Institution(
        String id,
        InstitutionKey key,
        String name,
        String email,
        String electronicAddress,
        InstitutionSource source,
        EmailStatus emailStatus,
        Instant updatedAt
) {

    public static Institution create(String id, InstitutionDraft draft, Instant now) {
        return new Institution(
                id,
                draft.key(),
                draft.name(),
                draft.email(),
                draft.electronicAddress(),
                draft.source(),
                draft.initialEmailStatus(),
                now
        );
    }

    public UpsertOutcome outcomeOf(InstitutionDraft draft) {
        if (!draft.source().mayOverwrite(source)) {
            return SKIPPED;
        }
        return sameAs(draft) ? UNCHANGED : UPDATED;
    }

    public Institution overwrittenBy(InstitutionDraft draft, Instant now) {
        var status = Objects.equals(email, draft.email()) ? emailStatus : draft.initialEmailStatus();
        return new Institution(
                id,
                key,
                draft.name(),
                draft.email(),
                draft.electronicAddress(),
                draft.source(),
                status,
                now
        );
    }

    public Institution withEmailStatus(EmailStatus status, Instant now) {
        return new Institution(
                id,
                key,
                name,
                email,
                electronicAddress,
                source,
                status,
                now
        );
    }

    public boolean isDeliverable() {
        return hasElectronicDelivery() || hasDeliverableEmail();
    }

    public boolean hasElectronicDelivery() {
        return ElectronicDeliveryAddress.isValid(electronicAddress);
    }

    public boolean hasDeliverableEmail() {
        return email != null && emailStatus.isDeliverable();
    }

    public boolean needsDomainCheck() {
        return email != null && emailStatus == UNCHECKED;
    }

    private boolean sameAs(InstitutionDraft draft) {
        return Objects.equals(name, draft.name()) && Objects.equals(email, draft.email())
                && Objects.equals(electronicAddress, draft.electronicAddress()) && source == draft.source();
    }
}