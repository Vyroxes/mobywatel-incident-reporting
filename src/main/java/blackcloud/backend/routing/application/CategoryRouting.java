package blackcloud.backend.routing.application;

import blackcloud.backend.report.domain.Report;
import blackcloud.backend.routing.domain.Decision;
import blackcloud.backend.routing.domain.RoutingEvent;
import blackcloud.backend.routing.domain.RoutingRules;
import blackcloud.backend.routing.domain.RoutingStep;
import blackcloud.backend.routing.domain.StepOutcome;
import blackcloud.backend.routing.domain.StoredDecision;
import blackcloud.backend.routing.infrastructure.DecisionRepositoryPort;
import blackcloud.backend.routing.infrastructure.RoutingEventRepositoryPort;
import blackcloud.backend.shared.domain.Category;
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
