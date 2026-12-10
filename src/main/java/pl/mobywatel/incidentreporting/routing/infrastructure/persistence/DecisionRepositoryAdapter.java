package pl.mobywatel.incidentreporting.routing.infrastructure.persistence;

import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.routing.infrastructure.DecisionRepositoryPort;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DecisionRepositoryAdapter implements DecisionRepositoryPort {

    private final DecisionJpaRepository repository;

    @Override
    public void insert(StoredDecision decision) {
        repository.save(new DecisionEntity(decision.reportId(), decision.outcome(), decision.reason(),
                decision.legalBasis(), decision.elapsedMillis(), decision.decidedAt()));
    }

    @Override
    public Optional<StoredDecision> findByReportId(String reportId) {
        return repository.findById(reportId).map(DecisionRepositoryAdapter::toDecision);
    }

    private static StoredDecision toDecision(DecisionEntity entity) {
        return new StoredDecision(entity.getReportId(), entity.getOutcome(), entity.getReason(),
                entity.getLegalBasis(), entity.getElapsedMillis(), entity.getDecidedAt());
    }
}