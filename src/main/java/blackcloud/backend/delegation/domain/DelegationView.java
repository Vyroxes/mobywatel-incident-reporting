package blackcloud.backend.delegation.domain;

import blackcloud.backend.report.domain.Report;

public record DelegationView(Delegation delegation, Report report) {
}
