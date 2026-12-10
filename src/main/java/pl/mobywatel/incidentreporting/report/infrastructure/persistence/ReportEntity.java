package pl.mobywatel.incidentreporting.report.infrastructure.persistence;

import static jakarta.persistence.EnumType.STRING;

import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.infrastructure.PersistableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = ReportEntity.TABLE)
@Getter
@NoArgsConstructor
@AllArgsConstructor
class ReportEntity extends PersistableEntity {

    static final String TABLE = "report";

    @Id
    private String id;

    private String number;

    private String clientId;

    private String userIdHash;

    private String idempotencyKey;

    private String photoId;

    private String afterPhotoId;

    private double latitude;

    private double longitude;

    private String address;

    @Enumerated(STRING)
    private Category category;

    @Enumerated(STRING)
    private Category suggestedCategory;

    @Enumerated(STRING)
    private ReportStatus status;

    private Instant createdAt;

    private Instant updatedAt;
}