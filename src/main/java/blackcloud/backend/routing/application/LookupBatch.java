package blackcloud.backend.routing.application;

import static blackcloud.backend.routing.application.EventDetails.withSource;
import static blackcloud.backend.routing.domain.StepOutcome.DONE;
import static blackcloud.backend.routing.domain.StepOutcome.FAILED;
import static blackcloud.backend.shared.domain.Elapsed.millisSince;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.Lookup;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.Registry;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.routing.domain.RoutingFacts;
import blackcloud.backend.routing.domain.RoutingStep;
import blackcloud.backend.shared.domain.GeoPoint;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.AsyncTaskExecutor;

@Slf4j
@RequiredArgsConstructor
class LookupBatch {

    private static final String LOOKUP_FAILED_LOG = "Lookup {} for report {} failed: {}";

    private final RoutingRun run;
    private final AsyncTaskExecutor executor;
    private final Duration timeout;
    private final Set<Registry> unavailable = ConcurrentHashMap.newKeySet();

    <T> CompletableFuture<T> start(RoutingStep step, Registry registry, Function<GeoPoint, Lookup<T>> call,
            Function<T, Map<String, Object>> describe) {
        var startedAt = System.nanoTime();
        return CompletableFuture.supplyAsync(() -> call.apply(run.report().location()), executor)
                .orTimeout(timeout.toMillis(), MILLISECONDS)
                .handle((lookup, error) -> error == null ? answered(step, lookup, describe, startedAt)
                        : unanswered(step, registry, error, startedAt));
    }

    RoutingFacts facts(CompletableFuture<ParcelInfo> parcel, CompletableFuture<ForestInfo> forest,
            CompletableFuture<ProtectedAreas> protectedAreas, CompletableFuture<RoadInfo> road) {
        return new RoutingFacts(run.report().category(), parcel.join(), forest.join(), protectedAreas.join(),
                road.join(), unavailable);
    }

    private <T> T answered(RoutingStep step, Lookup<T> lookup, Function<T, Map<String, Object>> describe,
            long startedAt) {
        run.record(step, DONE, withSource(describe.apply(lookup.value()), lookup.source()), millisSince(startedAt));
        return lookup.value();
    }

    private <T> T unanswered(RoutingStep step, Registry registry, Throwable error, long startedAt) {
        log.warn(LOOKUP_FAILED_LOG, step, run.report().number(), error.getMessage());
        unavailable.add(registry);
        run.record(step, FAILED, Map.of(), millisSince(startedAt));
        return null;
    }
}
