package pl.mobywatel.incidentreporting.routing.infrastructure;

import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import java.util.Optional;

public interface DecisionRepositoryPort {

    void insert(StoredDecision decision);

    Optional<StoredDecision> findByReportId(String reportId);
}