package blackcloud.backend.report.infrastructure;

import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;
import java.time.Instant;
import java.util.Optional;

public interface ReportRepositoryPort {

    void insert(Report report);

    Optional<Report> findById(String reportId);

    Optional<Report> findByIdempotencyKey(String clientId, String userIdHash, String idempotencyKey);

    Page<Report> findByUser(String clientId, String userIdHash, PageQuery page);

    void classify(String reportId, Category category, Category suggestedCategory, Instant updatedAt);

    void updateStatus(String reportId, ReportStatus status, Instant updatedAt);

    void resolve(String reportId, String afterPhotoId, Instant updatedAt);
}
