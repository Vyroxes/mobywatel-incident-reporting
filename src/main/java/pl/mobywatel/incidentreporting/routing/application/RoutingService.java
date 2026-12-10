package pl.mobywatel.incidentreporting.routing.application;

import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.NEEDS_REVIEW;
import static pl.mobywatel.incidentreporting.report.domain.ReportStatus.PROCESSING;
import static pl.mobywatel.incidentreporting.routing.application.EventDetails.receivedDetails;
import static pl.mobywatel.incidentreporting.routing.application.EventDetails.routingFailureDetails;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.DECISION;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.RECEIVED;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.DONE;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.FAILED;
import static pl.mobywatel.incidentreporting.shared.domain.RoutingReason.FALLBACK_ROUTING_FAILED;
import static pl.mobywatel.incidentreporting.shared.infrastructure.Executors.ROUTING;
import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

import pl.mobywatel.incidentreporting.delegation.application.DelegationFacade;
import pl.mobywatel.incidentreporting.report.application.ReportFacade;
import pl.mobywatel.incidentreporting.report.domain.ReportSubmitted;
import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.domain.RoutingFacts;
import pl.mobywatel.incidentreporting.routing.domain.RoutingRules;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.routing.infrastructure.DecisionRepositoryPort;
import pl.mobywatel.incidentreporting.routing.infrastructure.RoutingEventRepositoryPort;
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
        if (!run.problemVisible()) {
            return RoutingFacts.nothingVisible();
        }
        return run.report().category() == null
                ? facts.forReview(run)
                : facts.factsFor(run);
    }

    private void routingFailed(RoutingRun run, RuntimeException e) {
        log.error(ROUTING_FAILED_LOG, run.report().number(), e);
        run.record(DECISION, FAILED, routingFailureDetails());
        delegateToFallback(run);
    }

    private void delegateToFallback(RoutingRun run) {
        try {
            delegations.delegateToRegionalFallback(run.report().id(), FALLBACK_ROUTING_FAILED);
        } catch (RuntimeException e) {
            fallbackFailed(run, e);
        }
    }

    private void fallbackFailed(RoutingRun run, RuntimeException e) {
        log.error(ROUTING_FAILED_LOG, run.report().number(), e);
        reports.changeStatus(run.report().id(), NEEDS_REVIEW);
    }
}