package pl.mobywatel.incidentreporting.routing.application;

import static pl.mobywatel.incidentreporting.registry.domain.Registry.FORESTS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.PARCELS;
import static pl.mobywatel.incidentreporting.registry.domain.Registry.ROADS;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.FOREST;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.PARCEL;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.PROTECTED_AREAS;
import static pl.mobywatel.incidentreporting.routing.domain.RoutingStep.ROAD;
import static pl.mobywatel.incidentreporting.routing.domain.StepOutcome.SKIPPED;
import static pl.mobywatel.incidentreporting.shared.domain.Category.ROAD_DAMAGE;
import static pl.mobywatel.incidentreporting.shared.infrastructure.Executors.LOOKUP;

import pl.mobywatel.incidentreporting.registry.application.RegistryFacade;
import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.routing.domain.RoutingFacts;
import pl.mobywatel.incidentreporting.routing.domain.RoutingTimeout;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class FactsLookup {

    private final RegistryFacade registries;
    @Qualifier(LOOKUP)
    private final AsyncTaskExecutor executor;
    private final RoutingTimeout timeout;

    RoutingFacts factsFor(RoutingRun run) {
        var batch = new LookupBatch(run, executor, timeout.value());
        return batch.facts(parcel(batch), forest(batch), protectedAreas(batch), road(run, batch));
    }

    RoutingFacts forReview(RoutingRun run) {
        var batch = new LookupBatch(run, executor, timeout.value());
        return new RoutingFacts(null, parcel(batch).join(), null, null, null, Set.of());
    }

    private CompletableFuture<ParcelInfo> parcel(LookupBatch batch) {
        return batch.start(PARCEL, PARCELS, registries::parcel, EventDetails::parcelDetails);
    }

    private CompletableFuture<ForestInfo> forest(LookupBatch batch) {
        return batch.start(FOREST, FORESTS, registries::forest, EventDetails::forestDetails);
    }

    private CompletableFuture<ProtectedAreas> protectedAreas(LookupBatch batch) {
        return batch.start(PROTECTED_AREAS, Registry.PROTECTED_AREAS, registries::protectedAreas,
                EventDetails::protectedAreaDetails);
    }

    private CompletableFuture<RoadInfo> road(RoutingRun run, LookupBatch batch) {
        if (run.report().category() != ROAD_DAMAGE) {
            run.record(ROAD, SKIPPED, Map.of());
            return CompletableFuture.completedFuture(null);
        }
        return batch.start(ROAD, ROADS, registries::road, EventDetails::roadDetails);
    }
}