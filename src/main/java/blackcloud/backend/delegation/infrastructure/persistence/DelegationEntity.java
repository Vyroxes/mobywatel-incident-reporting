package blackcloud.backend.delegation.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import blackcloud.backend.delegation.domain.DelegationStatus;
import blackcloud.backend.delegation.domain.DeliveryChannel;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.shared.domain.RoutingReason;
import blackcloud.backend.shared.infrastructure.PersistableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = DelegationEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class DelegationEntity extends PersistableEntity {

    static final String TABLE = "delegation";

    @Id
    private String id;

    private String reportId;

    private String institutionId;

    @Enumerated(STRING)
    private InstitutionKind institutionKind;

    private String institutionName;

    @Enumerated(STRING)
    private RoutingReason reason;

    @Enumerated(STRING)
    private DeliveryChannel channel;

    private String address;

    private String deliveryReference;

    @Enumerated(STRING)
    private DelegationStatus status;

    private Instant sentAt;

    private Instant respondedAt;

    private String rejectionReason;

    private Instant expiresAt;

    private Instant createdAt;
}