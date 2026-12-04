package blackcloud.backend.routing.application;

import blackcloud.backend.report.domain.Report;
import blackcloud.backend.routing.domain.RoutingEvent;
import blackcloud.backend.routing.domain.RoutingStep;
import blackcloud.backend.routing.domain.StepOutcome;
import blackcloud.backend.routing.infrastructure.RoutingEventRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

record RoutingRun(Report report, boolean problemVisible, AtomicInteger sequence, Consumer<RoutingEvent> events,
        Clock clock) {

    static RoutingRun start(Report report, RoutingEventRepositoryPort events, Clock clock) {
        return new RoutingRun(report, true, new AtomicInteger(), events::insert, clock);
    }

    static RoutingRun forPreview(Report report, Clock clock) {
        return new RoutingRun(report, true, new AtomicInteger(), event -> {}, clock);
    }

    RoutingRun with(Report updated) {
        return new RoutingRun(updated, problemVisible, sequence, events, clock);
    }

    RoutingRun withoutProblem() {
        return new RoutingRun(report, false, sequence, events, clock);
    }

    void record(RoutingStep step, StepOutcome outcome, Map<String, Object> details) {
        record(step, outcome, details, 0);
    }

    void record(RoutingStep step, StepOutcome outcome, Map<String, Object> details, long durationMillis) {
        events.accept(
                new RoutingEvent(
                        report.id(),
                        sequence.incrementAndGet(),
                        step,
                        outcome,
                        details,
                        durationMillis,
                        Instant.now(clock)
                )
        );
    }
}