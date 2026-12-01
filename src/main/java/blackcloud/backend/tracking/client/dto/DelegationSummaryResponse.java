package blackcloud.backend.tracking.client.dto;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationStatus;
import blackcloud.backend.delegation.domain.DeliveryChannel;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.shared.domain.RoutingReason;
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