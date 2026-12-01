package blackcloud.backend.institution.infrastructure;

import blackcloud.backend.institution.domain.EmailStatus;

public interface EmailDomainCheckPort {

    EmailStatus check(String email);
}
