package pl.mobywatel.incidentreporting.delegation.client.dto;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus;
import pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.time.Instant;

public record DelegationResponse(
        String id,
        String institutionName,
        InstitutionKind institutionKind,
        RoutingReason reason,
        DelegationStatus status,
        DeliveryChannel channel,
        Instant sentAt,
        Instant respondedAt,
        String rejectionReason
) {

    public static DelegationResponse from(Delegation delegation) {
        return new DelegationResponse(
                delegation.id(),
                delegation.institutionName(),
                delegation.institutionKind(),
                delegation.reason(),
                delegation.status(),
                delegation.channel(),
                delegation.sentAt(),
                delegation.respondedAt(),
                delegation.rejectionReason()
        );
    }
}