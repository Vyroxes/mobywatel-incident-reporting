package blackcloud.backend.routing.infrastructure;

import blackcloud.backend.routing.domain.StoredDecision;
import java.util.Optional;

public interface DecisionRepositoryPort {

    void insert(StoredDecision decision);

    Optional<StoredDecision> findByReportId(String reportId);
}
