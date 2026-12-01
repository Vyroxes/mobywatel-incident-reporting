package blackcloud.backend.report.application;

import static blackcloud.backend.shared.domain.DomainException.conflict;
import static blackcloud.backend.shared.domain.DomainException.notFound;

import blackcloud.backend.photo.application.PhotoFacade;
import blackcloud.backend.photo.application.UploadPhotoCommand;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.report.domain.ReportSubmitted;
import blackcloud.backend.report.domain.SubmissionLimit;
import blackcloud.backend.report.domain.UserIdHasher;
import blackcloud.backend.report.domain.UserRef;
import blackcloud.backend.report.infrastructure.ReportRepositoryPort;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.Page;
import blackcloud.backend.shared.domain.PageQuery;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
class ReportService implements ReportFacade {

    private static final String NOT_FOUND_KEY = "report.not-found";
    private static final String DUPLICATE_KEY = "report.duplicate";
    private static final String SUBMITTED_LOG = "Report {} submitted by client {}";
    private static final String STATUS_LOG = "Report {} status {} -> {}";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReportRepositoryPort repository;
    private final PhotoFacade photos;
    private final UserIdHasher userIdHasher;
    private final SubmissionLimit submissionLimit;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @Override
    public SubmittedReport submit(SubmitReportCommand command) {
        var userIdHash = userIdHasher.hash(command.user());
        return repository.findByIdempotencyKey(command.user().clientId(), userIdHash, command.idempotencyKey())
                .map(SubmittedReport::replayed)
                .orElseGet(() -> created(command, userIdHash));
    }

    @Override
    public Report report(String reportId) {
        return repository.findById(reportId).orElseThrow(() -> notFound(NOT_FOUND_KEY));
    }

    @Override
    public Report reportOf(UserRef user, String reportId) {
        var userIdHash = userIdHasher.hash(user);
        return repository.findById(reportId)
                .filter(report -> report.belongsTo(user.clientId(), userIdHash))
                .orElseThrow(() -> notFound(NOT_FOUND_KEY));
    }

    @Override
    public Page<Report> reportsOf(UserRef user, PageQuery page) {
        return repository.findByUser(user.clientId(), userIdHasher.hash(user), page);
    }

    @Override
    @Transactional
    public void classify(String reportId, Category category, Category suggestedCategory) {
        repository.classify(reportId, category, suggestedCategory, Instant.now(clock));
    }

    @Override
    @Transactional
    public void changeStatus(String reportId, ReportStatus status) {
        var report = report(reportId);
        if (report.canMoveTo(status)) {
            repository.updateStatus(reportId, status, Instant.now(clock));
            log.info(STATUS_LOG, report.number(), report.status(), status);
        }
    }

    @Override
    @Transactional
    public void resolve(String reportId, String afterPhotoId) {
        repository.resolve(reportId, afterPhotoId, Instant.now(clock));
    }

    private SubmittedReport created(SubmitReportCommand command, String userIdHash) {
        submissionLimit.register(userIdHash);
        var photo = photos.upload(new UploadPhotoCommand(command.photo()));
        return accepted(Report.submit(UUID.randomUUID().toString(), command.toNewReport(userIdHash, photo.id()),
                RANDOM, Instant.now(clock)));
    }

    private SubmittedReport accepted(Report report) {
        transaction.executeWithoutResult(status -> insertAndAnnounce(report));
        log.info(SUBMITTED_LOG, report.number(), report.clientId());
        return SubmittedReport.fresh(report);
    }

    private void insertAndAnnounce(Report report) {
        insert(report);
        events.publishEvent(new ReportSubmitted(report));
    }

    private void insert(Report report) {
        try {
            repository.insert(report);
        } catch (DataIntegrityViolationException e) {
            throw conflict(DUPLICATE_KEY);
        }
    }
}
