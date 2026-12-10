package pl.mobywatel.incidentreporting.registry.infrastructure.persistence;

import pl.mobywatel.incidentreporting.registry.domain.Registry;
import pl.mobywatel.incidentreporting.registry.infrastructure.RegistryCachePort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
class RegistryCacheAdapter implements RegistryCachePort {

    private static final String KEY_FORMAT = "%s:%s";
    private static final String UNREADABLE_LOG = "Ignoring unreadable cache entry {}";

    private final RegistryCacheJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    public <T> Optional<T> find(Registry registry, GeoPoint point, Class<T> type) {
        var key = keyOf(registry, point);
        return repository.findById(key).flatMap(entry -> read(key, entry.getPayload(), type));
    }

    @Override
    public void store(Registry registry, GeoPoint point, Object value) {
        repository.save(new RegistryCacheEntity(keyOf(registry, point), registry,
                objectMapper.writeValueAsString(value), Instant.now(clock)));
    }

    private <T> Optional<T> read(String key, String payload, Class<T> type) {
        try {
            return Optional.of(objectMapper.readValue(payload, type));
        } catch (JacksonException e) {
            return unreadable(key);
        }
    }

    private static <T> Optional<T> unreadable(String key) {
        log.warn(UNREADABLE_LOG, key);
        return Optional.empty();
    }

    private static String keyOf(Registry registry, GeoPoint point) {
        return KEY_FORMAT.formatted(registry, point.roundedKey());
    }
}