package blackcloud.backend.photo.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.infrastructure.PersistableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = PhotoEntity.TABLE)
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
class PhotoEntity extends PersistableEntity {

    static final String TABLE = "photo";

    @Id
    private String id;

    private Double latitude;

    private Double longitude;

    private int width;

    private int height;

    private long sizeBytes;

    private Instant uploadedAt;

    @Enumerated(STRING)
    private Category suggestedCategory;

    private Double suggestionConfidence;

    private String suggestionSummary;

    private Boolean suggestionHazard;
}
