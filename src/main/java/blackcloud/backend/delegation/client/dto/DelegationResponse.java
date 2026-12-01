package blackcloud.backend.delegation.client.dto;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationStatus;
import blackcloud.backend.delegation.domain.DeliveryChannel;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.shared.domain.RoutingReason;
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