package blackcloud.backend.institution.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import blackcloud.backend.institution.domain.EmailStatus;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.institution.domain.InstitutionSource;
import blackcloud.backend.shared.infrastructure.PersistableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = InstitutionEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class InstitutionEntity extends PersistableEntity {

    static final String TABLE = "institution";

    @Id
    private String id;

    @Enumerated(STRING)
    private InstitutionKind kind;

    private String areaKey;

    private String name;

    private String email;

    private String electronicAddress;

    @Enumerated(STRING)
    private InstitutionSource source;

    @Enumerated(STRING)
    private EmailStatus emailStatus;

    private Instant updatedAt;
}
