package blackcloud.backend.institution.infrastructure.jst;

import static blackcloud.backend.institution.infrastructure.jst.JstConfig.JST_DIRECTORY_CLIENT;
import static blackcloud.backend.shared.domain.DomainException.unavailable;

import blackcloud.backend.institution.domain.InstitutionDraft;
import blackcloud.backend.institution.infrastructure.InstitutionDirectoryPort;
import blackcloud.backend.shared.domain.DomainException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
@RequiredArgsConstructor
class MswiaJstDirectoryAdapter implements InstitutionDirectoryPort {

    private static final String FAILED_KEY = "institution.import.failed";
    private static final String DOWNLOADED_LOG = "Downloaded JST directory: {} bytes, {} entries";
    private static final String FAILED_LOG = "JST directory download failed: {}";

    @Qualifier(JST_DIRECTORY_CLIENT)
    private final RestClient restClient;
    private final JstProperties properties;

    @Override
    public List<InstitutionDraft> download() {
        try {
            return parsed(nonEmpty(restClient.get().uri(properties.jstDirectoryUrl()).retrieve().body(byte[].class)));
        } catch (RestClientException | IllegalStateException e) {
            throw failed(e);
        }
    }

    private static byte[] nonEmpty(byte[] xls) {
        if (xls == null || xls.length == 0) {
            throw unavailable(FAILED_KEY);
        }
        return xls;
    }

    private static List<InstitutionDraft> parsed(byte[] xls) {
        var drafts = JstDirectoryParser.parse(xls);
        log.info(DOWNLOADED_LOG, xls.length, drafts.size());
        return drafts;
    }

    private static DomainException failed(RuntimeException e) {
        log.warn(FAILED_LOG, e.getMessage());
        return unavailable(FAILED_KEY);
    }
}
