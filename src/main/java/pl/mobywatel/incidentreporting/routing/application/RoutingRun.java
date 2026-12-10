package pl.mobywatel.incidentreporting.routing.application;

import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.domain.RoutingStep;
import pl.mobywatel.incidentreporting.routing.domain.StepOutcome;
import pl.mobywatel.incidentreporting.routing.infrastructure.RoutingEventRepositoryPort;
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