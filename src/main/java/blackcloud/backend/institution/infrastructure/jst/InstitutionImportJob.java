package blackcloud.backend.institution.infrastructure.jst;

import static blackcloud.backend.shared.infrastructure.Executors.LOOKUP;

import blackcloud.backend.institution.application.InstitutionFacade;
import blackcloud.backend.shared.domain.DomainException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class InstitutionImportJob {

    private static final String CRON = "${reports.institution.jst-import-cron}";
    private static final String IMPORT_FAILED_LOG = "Scheduled JST directory import failed: {}";

    private final InstitutionFacade institutions;
    private final JstProperties properties;

    @Async(LOOKUP)
    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        institutions.reloadFile();
        if (!institutions.hasDirectoryImport()) {
            firstDirectoryImport();
        }
    }

    private void firstDirectoryImport() {
        institutions.loadDirectorySnapshot();
        if (properties.jstImportOnStartup()) {
            importDirectory();
        }
    }

    @Scheduled(cron = CRON)
    public void importDirectory() {
        try {
            institutions.importDirectory();
        } catch (DomainException e) {
            log.warn(IMPORT_FAILED_LOG, e.getMessage());
        }
    }
}
