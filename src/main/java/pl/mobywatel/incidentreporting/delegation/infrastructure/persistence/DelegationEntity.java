package pl.mobywatel.incidentreporting.delegation.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus;
import pl.mobywatel.incidentreporting.delegation.domain.DeliveryChannel;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import pl.mobywatel.incidentreporting.shared.infrastructure.PersistableEntity;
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