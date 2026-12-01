package blackcloud.backend.tracking.domain;

import static blackcloud.backend.routing.domain.RoutingStep.CATEGORY;
import static blackcloud.backend.routing.domain.RoutingStep.FOREST;
import static blackcloud.backend.routing.domain.RoutingStep.PARCEL;
import static blackcloud.backend.routing.domain.RoutingStep.PROTECTED_AREAS;

import blackcloud.backend.routing.domain.RoutingEvent;
import java.util.List;

public record ReportFindings(
        String municipality,
        String county,
        String forestOwnership,
        String forestDistrict,
        String forestRange,
        String forestAddress,
        List<ProtectedAreaFinding> protectedAreas,
        String categorySource,
        String aiSummary
) {

    public static ReportFindings from(List<RoutingEvent> events) {
        return from(StepDetails.of(events, PARCEL), StepDetails.of(events, FOREST),
                StepDetails.of(events, PROTECTED_AREAS), StepDetails.of(events, CATEGORY));
    }

    private static ReportFindings from(StepDetails parcel, StepDetails forest, StepDetails protectedAreas,
            StepDetails category) {
        return new ReportFindings(
                parcel.text("municipality"),
                parcel.text("county"),
                forest.text("ownership"),
                forest.text("district"),
                forest.text("range"),
                forest.text("forestAddress"),
                protectedAreas.protectedAreas(),
                category.text("source"),
                category.text("summary")
        );
    }
}
