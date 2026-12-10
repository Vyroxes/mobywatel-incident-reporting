package pl.mobywatel.incidentreporting.registry.domain;

import static pl.mobywatel.incidentreporting.registry.domain.LookupSource.CACHE;
import static pl.mobywatel.incidentreporting.registry.domain.LookupSource.LIVE;

public record Lookup<T>(T value, LookupSource source) {

    public static <T> Lookup<T> live(T value) {
        return new Lookup<>(value, LIVE);
    }

    public static <T> Lookup<T> cached(T value) {
        return new Lookup<>(value, CACHE);
    }
}