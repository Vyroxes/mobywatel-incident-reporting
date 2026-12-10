package pl.mobywatel.incidentreporting.institution.infrastructure.dns;

import static pl.mobywatel.incidentreporting.institution.domain.EmailAddress.domainOf;
import static pl.mobywatel.incidentreporting.institution.domain.EmailAddress.isValidSyntax;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.DOMAIN_OK;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.INVALID;
import static pl.mobywatel.incidentreporting.institution.domain.EmailStatus.UNCHECKED;

import pl.mobywatel.incidentreporting.institution.domain.EmailStatus;
import pl.mobywatel.incidentreporting.institution.infrastructure.EmailDomainCheckPort;
import java.util.Hashtable;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.naming.NameNotFoundException;
import javax.naming.NamingException;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class DnsEmailDomainCheckAdapter implements EmailDomainCheckPort {

    private static final Hashtable<String, String> DNS_ENVIRONMENT = new Hashtable<>(Map.of(
            "java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory",
            "java.naming.provider.url", "dns:",
            "com.sun.jndi.dns.timeout.initial", "2000",
            "com.sun.jndi.dns.timeout.retries", "1"));
    private static final String MX = "MX";
    private static final String A = "A";
    private static final String CHECKED_LOG = "E-mail domain {} -> {}";
    private static final String DNS_FAILED_LOG = "DNS lookup of {} failed: {}";

    private final EmailCheckProperties properties;
    private final Map<String, EmailStatus> checkedDomains = new ConcurrentHashMap<>();

    @Override
    public EmailStatus check(String email) {
        if (!isValidSyntax(email)) {
            return INVALID;
        }
        return properties.mxCheck() ? checkedDomain(domainOf(email)) : UNCHECKED;
    }

    private EmailStatus checkedDomain(String domain) {
        return Optional.ofNullable(checkedDomains.get(domain)).orElseGet(() -> lookedUp(domain));
    }

    private EmailStatus lookedUp(String domain) {
        var status = lookup(domain);
        log.info(CHECKED_LOG, domain, status);
        return status == UNCHECKED ? status : remembered(domain, status);
    }

    private EmailStatus remembered(String domain, EmailStatus status) {
        checkedDomains.put(domain, status);
        return status;
    }

    private static EmailStatus lookup(String domain) {
        try {
            return mailRecordsOf(new InitialDirContext(DNS_ENVIRONMENT), domain);
        } catch (NamingException e) {
            return failed(domain, e);
        }
    }

    private static EmailStatus mailRecordsOf(DirContext context, String domain) throws NamingException {
        try {
            return hasRecord(context, domain, MX) || hasRecord(context, domain, A) ? DOMAIN_OK : INVALID;
        } finally {
            context.close();
        }
    }

    private static boolean hasRecord(DirContext context, String domain, String type) throws NamingException {
        return context.getAttributes(domain, new String[] {type}).size() > 0;
    }

    private static EmailStatus failed(String domain, NamingException e) {
        return switch (e) {
            case NameNotFoundException _ -> INVALID;
            default -> unanswered(domain, e);
        };
    }

    private static EmailStatus unanswered(String domain, NamingException e) {
        log.warn(DNS_FAILED_LOG, domain, e.getMessage());
        return UNCHECKED;
    }
}