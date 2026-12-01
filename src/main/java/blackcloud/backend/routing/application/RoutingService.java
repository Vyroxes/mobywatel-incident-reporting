package blackcloud.backend.routing.application;

import static blackcloud.backend.report.domain.ReportStatus.NEEDS_REVIEW;
import static blackcloud.backend.report.domain.ReportStatus.PROCESSING;
import static blackcloud.backend.routing.application.EventDetails.receivedDetails;
import static blackcloud.backend.routing.application.EventDetails.routingFailureDetails;
import static blackcloud.backend.routing.domain.RoutingStep.DECISION;
import static blackcloud.backend.routing.domain.RoutingStep.RECEIVED;
import static blackcloud.backend.routing.domain.StepOutcome.DONE;
import static blackcloud.backend.routing.domain.StepOutcome.FAILED;
import static blackcloud.backend.shared.domain.RoutingReason.FALLBACK_ROUTING_FAILED;
import static blackcloud.backend.shared.infrastructure.Executors.ROUTING;
import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

import blackcloud.backend.delegation.application.DelegationFacade;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.report.application.ReportFacade;
import blackcloud.backend.report.domain.ReportSubmitted;
import blackcloud.backend.routing.domain.RoutingEvent;
import blackcloud.backend.routing.domain.RoutingFacts;
import blackcloud.backend.routing.domain.RoutingRules;
import blackcloud.backend.routing.domain.StoredDecision;
import blackcloud.backend.routing.infrastructure.DecisionRepositoryPort;
import blackcloud.backend.routing.infrastructure.RoutingEventRepositoryPort;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Service
@RequiredArgsConstructor
class RoutingService implements RoutingFacade {

    private static final String ROUTING_FAILED_LOG = "Routing of report {} failed";

    private final ReportFacade reports;
    private final DelegationFacade delegations;
    private final RoutingRules rules;
    private final RoutingEventRepositoryPort events;
    private final DecisionRepositoryPort decisions;
    private final CategoryStep categories;
    private final FactsLookup facts;
    private final DecisionExecution execution;
    private final Clock clock;

    @Async(ROUTING)
    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void onReportSubmitted(ReportSubmitted submitted) {
        route(submitted.report().id());
    }

    @Override
    public void route(String reportId) {
        routeSafely(RoutingRun.start(reports.report(reportId), events, clock));
    }

    @Override
    public List<RoutingEvent> events(String reportId, int afterSequence) {
        return events.findAfter(reportId, afterSequence);
    }

    @Override
    public Optional<StoredDecision> decision(String reportId) {
        return decisions.findByReportId(reportId);
    }

    private void routeSafely(RoutingRun run) {
        try {
            routeReport(run);
        } catch (RuntimeException e) {
            routingFailed(run, e);
        }
    }

    private void routeReport(RoutingRun received) {
        reports.changeStatus(received.report().id(), PROCESSING);
        received.record(RECEIVED, DONE, receivedDetails(received.report()));
        var run = categories.classified(received);
        execution.execute(run, rules.decide(factsFor(run)));
    }

    private RoutingFacts factsFor(RoutingRun run) {
        return run.problemVisible() ? problemFacts(run) : RoutingFacts.nothingVisible();
    }

    private RoutingFacts problemFacts(RoutingRun run) {
        var report = run.report();
        return report.isEmergency() ? RoutingFacts.emergency(report.category()) : facts.factsFor(run);
    }

    private void routingFailed(RoutingRun run, RuntimeException e) {
        log.error(ROUTING_FAILED_LOG, run.report().number(), e);
        run.record(DECISION, FAILED, routingFailureDetails());
        delegateToFallback(run);
    }

    private void delegateToFallback(RoutingRun run) {
        try {
            delegations.delegate(run.report().id(), DelegationTarget.fallback(FALLBACK_ROUTING_FAILED));
        } catch (RuntimeException e) {
            fallbackFailed(run, e);
        }
    }

    private void fallbackFailed(RoutingRun run, RuntimeException e) {
        log.error(ROUTING_FAILED_LOG, run.report().number(), e);
        reports.changeStatus(run.report().id(), NEEDS_REVIEW);
    }
}
