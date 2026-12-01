package blackcloud.backend.registry.domain;

import static blackcloud.backend.registry.domain.LookupSource.CACHE;
import static blackcloud.backend.registry.domain.LookupSource.LIVE;

public record Lookup<T>(T value, LookupSource source) {

    public static <T> Lookup<T> live(T value) {
        return new Lookup<>(value, LIVE);
    }

    public static <T> Lookup<T> cached(T value) {
        return new Lookup<>(value, CACHE);
    }
}
