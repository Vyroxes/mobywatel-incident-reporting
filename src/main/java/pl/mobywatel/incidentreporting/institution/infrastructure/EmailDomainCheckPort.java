package pl.mobywatel.incidentreporting.institution.infrastructure;

import pl.mobywatel.incidentreporting.institution.domain.EmailStatus;

public interface EmailDomainCheckPort {

    EmailStatus check(String email);
}