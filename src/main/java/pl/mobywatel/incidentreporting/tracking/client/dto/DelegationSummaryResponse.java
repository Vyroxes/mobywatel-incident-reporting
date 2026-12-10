package pl.mobywatel.incidentreporting.tracking.client.dto;

import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus;
import pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import java.time.Instant;

public record DelegationSummaryResponse(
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

    public static DelegationSummaryResponse from(Delegation delegation) {
        return new DelegationSummaryResponse(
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