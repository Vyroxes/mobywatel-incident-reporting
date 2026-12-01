package blackcloud.backend.routing.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import blackcloud.backend.routing.domain.RoutingStep;
import blackcloud.backend.routing.domain.StepOutcome;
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
@Table(name = RoutingEventEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class RoutingEventEntity extends PersistableEntity {

    static final String TABLE = "routing_event";

    @Id
    private String id;

    private String reportId;

    private int sequence;

    @Enumerated(STRING)
    private RoutingStep step;

    @Enumerated(STRING)
    private StepOutcome outcome;

    private String details;

    private long durationMillis;

    private Instant occurredAt;
}
