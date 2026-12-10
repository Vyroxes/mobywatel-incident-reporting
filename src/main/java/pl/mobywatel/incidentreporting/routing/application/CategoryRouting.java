package pl.mobywatel.incidentreporting.routing.application;

import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.routing.domain.Decision;
import pl.mobywatel.incidentreporting.routing.domain.RoutingEvent;
import pl.mobywatel.incidentreporting.routing.domain.RoutingRules;
import pl.mobywatel.incidentreporting.routing.domain.RoutingStep;
import pl.mobywatel.incidentreporting.routing.domain.StepOutcome;
import pl.mobywatel.incidentreporting.routing.domain.StoredDecision;
import pl.mobywatel.incidentreporting.routing.infrastructure.DecisionRepositoryPort;
import pl.mobywatel.incidentreporting.routing.infrastructure.RoutingEventRepositoryPort;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import java.time.Clock;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CategoryRouting {

    private final FactsLookup facts;
    private final RoutingRules rules;
    private final RoutingEventRepositoryPort events;
    private final DecisionRepositoryPort decisions;
    private final Clock clock;

    public Decision preview(Report report, Category category) {
        return rules.decide(facts.factsFor(RoutingRun.forPreview(report.withCategory(category), clock)));
    }

    public void record(Report before, Category category, String institution, String reason, Decision decision) {
        var now = clock.instant();
        var sequence = events.findAfter(before.id(), 0).stream().mapToInt(RoutingEvent::sequence).max().orElse(0);
        var details = new LinkedHashMap<String, Object>();
        details.put("previousCategory", before.category());
        details.put("category", category);
        details.put("institution", institution);
        details.put("reason", reason);
        events.insert(new RoutingEvent(before.id(), sequence + 1, RoutingStep.CATEGORY_CORRECTION,
                StepOutcome.DONE, details, 0, now));
        decisions.insert(StoredDecision.of(before.id(), decision, 0, now));
    }
}
