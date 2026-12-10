package pl.mobywatel.incidentreporting.routing.infrastructure.persistence;

import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.infrastructure.RoutingEventRepositoryPort;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
class RoutingEventRepositoryAdapter implements RoutingEventRepositoryPort {

    private final RoutingEventJpaRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    public void insert(RoutingEvent event) {
        repository.save(new RoutingEventEntity(UUID.randomUUID().toString(), event.reportId(), event.sequence(),
                event.step(), event.outcome(), objectMapper.writeValueAsString(event.details()),
                event.durationMillis(), event.occurredAt()));
    }

    @Override
    public List<RoutingEvent> findAfter(String reportId, int afterSequence) {
        return repository.findByReportIdAndSequenceGreaterThanOrderBySequenceAsc(reportId, afterSequence).stream()
                .map(this::toEvent)
                .toList();
    }

    private RoutingEvent toEvent(RoutingEventEntity entity) {
        return new RoutingEvent(entity.getReportId(), entity.getSequence(), entity.getStep(), entity.getOutcome(),
                detailsOf(entity.getDetails()), entity.getDurationMillis(), entity.getOccurredAt());
    }

    private Map<String, Object> detailsOf(String json) {
        return objectMapper.readerForMapOf(Object.class).readValue(json);
    }
}