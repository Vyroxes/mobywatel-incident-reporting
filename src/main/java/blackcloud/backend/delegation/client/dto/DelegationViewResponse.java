package blackcloud.backend.delegation.client.dto;

import blackcloud.backend.delegation.domain.DelegationView;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.shared.domain.Category;
import java.time.Instant;

public record DelegationViewResponse(
        DelegationResponse delegation,
        String reportNumber,
        Category category,
        ReportStatus reportStatus,
        double latitude,
        double longitude,
        String address,
        Instant submittedAt,
        boolean hasAfterPhoto,
        Instant expiresAt
) {

    public static DelegationViewResponse from(DelegationView view) {
        var report = view.report();
        return new DelegationViewResponse(
                DelegationResponse.from(view.delegation()),
                report.number(),
                report.category(),
                report.status(),
                report.location().latitude(),
                report.location().longitude(),
                report.address(),
                report.createdAt(),
                report.afterPhotoId() != null,
                view.delegation().expiresAt()
        );
    }
}