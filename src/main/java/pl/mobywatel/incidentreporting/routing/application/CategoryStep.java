package pl.mobywatel.incidentreporting.routing.application;

import static pl.mobywatel.incidentreporting.routing.application.EventDetails.aiCategoryDetails;
import static pl.mobywatel.incidentreporting.routing.application.EventDetails.aiFailureDetails;
import static pl.mobywatel.incidentreporting.routing.application.EventDetails.aiNoProblemDetails;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.CATEGORY;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.DONE;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.FAILED;
import static pl.mobywatel.incidentreporting.shared.domain.Elapsed.millisSince;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.application.PhotoFacade;
import pl.mobywatel.incidentreporting.report.application.ReportFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CategoryStep {

    private final ReportFacade reports;
    private final PhotoFacade photos;

    RoutingRun classified(RoutingRun run) {
        return suggested(run, System.nanoTime());
    }

    private RoutingRun suggested(RoutingRun run, long startedAt) {
        return photos.suggestCategory(run.report().photoId())
                .map(suggestion -> applied(run, suggestion, startedAt))
                .orElseGet(() -> unclassified(run, startedAt));
    }

    private RoutingRun applied(RoutingRun run, CategorySuggestion suggestion, long startedAt) {
        return suggestion.showsProblem() ? categorized(run, suggestion, startedAt)
                : nothingVisible(run, suggestion, startedAt);
    }

    private RoutingRun categorized(RoutingRun run, CategorySuggestion suggestion, long startedAt) {
        reports.classify(run.report().id(), suggestion.category(), suggestion.category());
        run.record(CATEGORY, DONE, aiCategoryDetails(suggestion), millisSince(startedAt));
        return run.with(reports.report(run.report().id()));
    }

    private static RoutingRun nothingVisible(RoutingRun run, CategorySuggestion suggestion, long startedAt) {
        run.record(CATEGORY, DONE, aiNoProblemDetails(suggestion), millisSince(startedAt));
        return run.withoutProblem();
    }

    private static RoutingRun unclassified(RoutingRun run, long startedAt) {
        run.record(CATEGORY, FAILED, aiFailureDetails(), millisSince(startedAt));
        return run;
    }
}