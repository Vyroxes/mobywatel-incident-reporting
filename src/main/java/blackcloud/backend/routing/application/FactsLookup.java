package blackcloud.backend.routing.application;

import static blackcloud.backend.registry.domain.Registry.FORESTS;
import static blackcloud.backend.registry.domain.Registry.PARCELS;
import static blackcloud.backend.registry.domain.Registry.ROADS;
import static blackcloud.backend.routing.domain.RoutingStep.FOREST;
import static blackcloud.backend.routing.domain.RoutingStep.PARCEL;
import static blackcloud.backend.routing.domain.RoutingStep.PROTECTED_AREAS;
import static blackcloud.backend.routing.domain.RoutingStep.ROAD;
import static blackcloud.backend.routing.domain.StepOutcome.SKIPPED;
import static blackcloud.backend.shared.domain.Category.ROAD_DAMAGE;
import static blackcloud.backend.shared.infrastructure.Executors.LOOKUP;

import blackcloud.backend.registry.application.RegistryFacade;
import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.routing.domain.RoutingFacts;
import blackcloud.backend.routing.domain.RoutingTimeout;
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