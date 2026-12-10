package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import pl.mobywatel.incidentreporting.institution.application.InstitutionFacade;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class InstitutionFileWatcher {

    private static final String INTERVAL = "${reports.institution.file-check-interval:3s}";
    private static final String CHANGED_LOG = "Institutions file {} changed, reloading";
    private static final String RELOAD_FAILED_LOG = "Reloading institutions file failed";

    private final InstitutionFacade institutions;
    private final InstitutionFileProperties properties;
    private final AtomicReference<FileVersion> lastSeen = new AtomicReference<>();

    @Scheduled(fixedDelayString = INTERVAL, initialDelayString = INTERVAL)
    public void reloadWhenChanged() {
        var current = FileVersion.of(properties.file());
        if (current.changedSince(lastSeen.getAndSet(current))) {
            reload();
        }
    }

    private void reload() {
        log.info(CHANGED_LOG, properties.file());
        reloadIgnoringFailure();
    }

    private void reloadIgnoringFailure() {
        try {
            institutions.reloadFile();
        } catch (RuntimeException e) {
            log.warn(RELOAD_FAILED_LOG, e);
        }
    }
}