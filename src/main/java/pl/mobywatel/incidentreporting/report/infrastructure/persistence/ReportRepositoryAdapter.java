package pl.mobywatel.incidentreporting.report.infrastructure.persistence;

import pl.mobywatel.incidentreporting.report.domain.Report;
import pl.mobywatel.incidentreporting.report.domain.ReportStatus;
import pl.mobywatel.incidentreporting.report.infrastructure.ReportRepositoryPort;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import pl.mobywatel.incidentreporting.shared.domain.Page;
import pl.mobywatel.incidentreporting.shared.domain.PageQuery;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ReportRepositoryAdapter implements ReportRepositoryPort {

    private final ReportJpaRepository repository;

    @Override
    public void insert(Report report) {
        repository.saveAndFlush(toEntity(report));
    }

    @Override
    public Optional<Report> findById(String reportId) {
        return repository.findById(reportId).map(ReportRepositoryAdapter::toReport);
    }

    @Override
    public Optional<Report> findByIdempotencyKey(String clientId, String userIdHash, String idempotencyKey) {
        return repository.findByClientIdAndUserIdHashAndIdempotencyKey(clientId, userIdHash, idempotencyKey)
                .map(ReportRepositoryAdapter::toReport);
    }

    @Override
    public Page<Report> findByUser(String clientId, String userIdHash, PageQuery page) {
        var result = repository.findByClientIdAndUserIdHashOrderByCreatedAtDescIdAsc(clientId, userIdHash,
                PageRequest.of(page.page(), page.size())).map(ReportRepositoryAdapter::toReport);
        return new Page<>(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Override
    public void classify(String reportId, Category category, Category suggestedCategory, Instant updatedAt) {
        repository.classify(reportId, category, suggestedCategory, updatedAt);
    }

    @Override
    public void updateStatus(String reportId, ReportStatus status, Instant updatedAt) {
        repository.updateStatus(reportId, status, updatedAt);
    }

    @Override
    public void resolve(String reportId, String afterPhotoId, Instant updatedAt) {
        repository.resolve(reportId, afterPhotoId, updatedAt);
    }

    private static Report toReport(ReportEntity entity) {
        return new Report(
                entity.getId(),
                entity.getNumber(),
                entity.getClientId(),
                entity.getUserIdHash(),
                entity.getIdempotencyKey(),
                entity.getPhotoId(),
                entity.getAfterPhotoId(),
                GeoPoint.of(entity.getLatitude(), entity.getLongitude()),
                entity.getAddress(),
                entity.getCategory(),
                entity.getSuggestedCategory(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static ReportEntity toEntity(Report report) {
        return new ReportEntity(
                report.id(),
                report.number(),
                report.clientId(),
                report.userIdHash(),
                report.idempotencyKey(),
                report.photoId(),
                report.afterPhotoId(),
                report.location().latitude(),
                report.location().longitude(),
                report.address(),
                report.category(),
                report.suggestedCategory(),
                report.status(),
                report.createdAt(),
                report.updatedAt()
        );
    }
}