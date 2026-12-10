package pl.mobywatel.incidentreporting.routing.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import pl.mobywatel.incidentreporting.routing.domain.DecisionOutcome;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = DecisionEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class DecisionEntity {

    static final String TABLE = "routing_decision";

    @Id
    private String reportId;

    @Enumerated(STRING)
    private DecisionOutcome outcome;

    @Enumerated(STRING)
    private RoutingReason reason;

    private String legalBasis;

    private long elapsedMillis;

    private Instant decidedAt;
}