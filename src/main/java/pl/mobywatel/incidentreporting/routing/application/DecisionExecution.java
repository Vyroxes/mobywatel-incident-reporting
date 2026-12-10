package pl.mobywatel.incidentreporting.routing.application;

import static pl.mobywatel.incidentreporting.routing.application.EventDetails.decisionDetails;
import static pl.mobywatel.incidentreporting.routing.application.EventDetails.delegationDetails;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.DECISION;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.DELEGATION;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.DONE;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.FAILED;
import static pl.mobywatel.incidentreporting.shared.domain.Elapsed.millisSince;

import pl.mobywatel.incidentreporting.delegation.application.DelegationFacade;
import pl.mobywatel.incidentreporting.delegation.domain.Delegation;
import pl.mobywatel.incidentreporting.report.application.ReportFacade;
import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.routing.domain.Decision;
import pl.mobywatel.incidentreporting.routing.domain.StepOutcome;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.routing.infrastructure.DecisionRepositoryPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class DecisionExecution {

    private static final String ROUTED_LOG = "Report {} routed in {} ms: {} ({})";

    private final ReportFacade reports;
    private final DelegationFacade delegations;
    private final DecisionRepositoryPort decisions;
    private final Clock clock;

    void execute(RoutingRun run, Decision decision) {
        run.record(DECISION, DONE, decisionDetails(decision));
        carryOut(run, decision);
        store(run.report(), decision);
    }

    private void carryOut(RoutingRun run, Decision decision) {
        switch (decision.outcome()) {
            case DELEGATE -> delegate(run, decision, System.nanoTime());
            case NEEDS_REVIEW -> reports.changeStatus(run.report().id(), ReportStatus.NEEDS_REVIEW);
            case NOT_PUBLIC_ROAD -> reports.changeStatus(run.report().id(), ReportStatus.NOT_PUBLIC_ROAD);
            case REJECTED -> reports.changeStatus(run.report().id(), ReportStatus.REJECTED);
        }
    }

    private void delegate(RoutingRun run, Decision decision, long startedAt) {
        var created = delegations.delegate(run.report().id(), decision.target());
        run.record(DELEGATION, outcomeOf(created), delegationDetails(created), millisSince(startedAt));
    }

    private void store(Report report, Decision decision) {
        var now = Instant.now(clock);
        var elapsed = Duration.between(report.createdAt(), now).toMillis();
        decisions.insert(StoredDecision.of(report.id(), decision, elapsed, now));
        log.info(ROUTED_LOG, report.number(), elapsed, decision.outcome(), decision.reason());
    }

    private static StepOutcome outcomeOf(List<Delegation> created) {
        return created.stream().anyMatch(Delegation::isDelivered) ? DONE : FAILED;
    }
}