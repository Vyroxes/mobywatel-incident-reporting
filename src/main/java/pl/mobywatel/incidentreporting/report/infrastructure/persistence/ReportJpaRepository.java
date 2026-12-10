package pl.mobywatel.incidentreporting.report.infrastructure.persistence;

import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ReportJpaRepository extends JpaRepository<ReportEntity, String> {

    String CLASSIFY = """
            update ReportEntity r
               set r.category = :category,
                   r.suggestedCategory = :suggestedCategory,
                   r.updatedAt = :updatedAt
             where r.id = :id
            """;

    String UPDATE_STATUS = """
            update ReportEntity r set r.status = :status, r.updatedAt = :updatedAt where r.id = :id
            """;

    String RESOLVE = """
            update ReportEntity r
               set r.status = pl.mobywatel.incidentreporting.report.domain.ReportStatus.RESOLVED,
                   r.afterPhotoId = :afterPhotoId,
                   r.updatedAt = :updatedAt
             where r.id = :id
            """;

    Optional<ReportEntity> findByClientIdAndUserIdHashAndIdempotencyKey(String clientId, String userIdHash,
            String idempotencyKey);

    Page<ReportEntity> findByClientIdAndUserIdHashOrderByCreatedAtDescIdAsc(String clientId, String userIdHash,
            Pageable pageable);

    @Modifying
    @Query(CLASSIFY)
    void classify(String id, Category category, Category suggestedCategory, Instant updatedAt);

    @Modifying
    @Query(UPDATE_STATUS)
    void updateStatus(String id, ReportStatus status, Instant updatedAt);

    @Modifying
    @Query(RESOLVE)
    void resolve(String id, String afterPhotoId, Instant updatedAt);
}