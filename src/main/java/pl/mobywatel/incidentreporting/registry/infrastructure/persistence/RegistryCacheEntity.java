package pl.mobywatel.incidentreporting.registry.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import pl.mobywatel.incidentreporting.registry.domain.Registry;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = RegistryCacheEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class RegistryCacheEntity {

    static final String TABLE = "registry_cache";

    @Id
    private String cacheKey;

    @Enumerated(STRING)
    private Registry registry;

    private String payload;

    private Instant fetchedAt;
}