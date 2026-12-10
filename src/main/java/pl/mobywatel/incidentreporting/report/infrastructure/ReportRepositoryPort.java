package pl.mobywatel.incidentreporting.report.infrastructure;

import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.domain.Page;
import pl.mobywatel.incidentreporting.shared.domain.PageQuery;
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