package pl.mobywatel.incidentreporting.institution.application;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.FILE;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.JST_IMPORT;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.PATTERN;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import pl.mobywatel.incidentreporting.institution.domain.DraftBatch;
import pl.mobywatel.incidentreporting.institution.domain.ForestDistrictEmailPattern;
import pl.mobywatel.incidentreporting.institution.domain.ImportSummary;
import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionLookup;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import pl.mobywatel.incidentreporting.institution.infrastructure.EmailDomainCheckPort;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionDirectoryPort;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionFilePort;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
class InstitutionService implements InstitutionFacade {

    private static final int CHUNK_SIZE = 500;
    private static final String APPLIED_LOG = "Institutions from {}: {}";

    private final InstitutionRepositoryPort repository;
    private final InstitutionDirectoryPort directory;
    private final InstitutionFilePort file;
    private final EmailDomainCheckPort domainCheck;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @Override
    public Optional<Institution> resolve(InstitutionLookup lookup) {
        var found = repository.findByKeys(lookup.candidates());
        return preferred(lookup.candidates().stream().map(found::get).filter(Objects::nonNull).toList())
                .or(() -> fromPattern(lookup))
                .map(this::storedWithCheckedDomain);
    }

    @Override
    public void importDirectory() {
        apply(JST_IMPORT, directory.download());
    }

    @Override
    public void reloadFile() {
        apply(FILE, file.read());
    }

    @Override
    public void loadDirectorySnapshot() {
        apply(JST_IMPORT, file.readDirectorySnapshot());
    }

    @Override
    public boolean hasDirectoryImport() {
        return repository.countBySource(JST_IMPORT) > 0;
    }

    private void apply(InstitutionSource source, List<InstitutionDraft> drafts) {
        var summary = chunksOf(uniqueByKey(drafts)).stream()
                .map(chunk -> transaction.execute(status -> applyChunk(source, chunk)))
                .reduce(ImportSummary.empty(source), ImportSummary::plus);
        log.info(APPLIED_LOG, source, summary);
    }

    private ImportSummary applyChunk(InstitutionSource source, List<InstitutionDraft> chunk) {
        var batch = new DraftBatch(chunk, repository.findByKeys(chunk.stream().map(InstitutionDraft::key).toList()));
        var now = Instant.now(clock);
        repository.insertAll(batch.created(() -> UUID.randomUUID().toString(), now));
        repository.updateAll(batch.updated(now));
        return batch.summary(source);
    }

    private Optional<Institution> fromPattern(InstitutionLookup lookup) {
        return switch (lookup.primary().kind()) {
            case FOREST_DISTRICT -> fromForestDistrictPattern(lookup);
            default -> Optional.empty();
        };
    }

    private Optional<Institution> fromForestDistrictPattern(InstitutionLookup lookup) {
        return ForestDistrictEmailPattern.draftFor(lookup.primary(), lookup.nameHint(), lookup.regionHint())
                .map(this::storedPattern);
    }

    private Institution storedPattern(InstitutionDraft draft) {
        apply(PATTERN, List.of(draft));
        return repository.findByKeys(List.of(draft.key())).get(draft.key());
    }

    private Institution storedWithCheckedDomain(Institution institution) {
        var checked = institution.needsDomainCheck() ? withCheckedDomain(institution) : institution;
        if (checked.emailStatus() != institution.emailStatus()) {
            transaction.executeWithoutResult(status -> repository.updateAll(List.of(checked)));
        }
        return checked;
    }

    private Institution withCheckedDomain(Institution institution) {
        var status = domainCheck.check(institution.email());
        return status == institution.emailStatus() ? institution
                : institution.withEmailStatus(status, Instant.now(clock));
    }

    private static Optional<Institution> preferred(List<Institution> existing) {
        return existing.stream()
                .filter(Institution::isDeliverable)
                .findFirst()
                .or(() -> existing.stream().findFirst());
    }

    private static List<InstitutionDraft> uniqueByKey(List<InstitutionDraft> drafts) {
        return List.copyOf(drafts.stream()
                .collect(toMap(InstitutionDraft::key, identity(), (first, second) -> second, LinkedHashMap::new))
                .values());
    }

    private static List<List<InstitutionDraft>> chunksOf(List<InstitutionDraft> drafts) {
        return IntStream.iterate(0, start -> start < drafts.size(), start -> start + CHUNK_SIZE)
                .mapToObj(start -> drafts.subList(start, Math.min(start + CHUNK_SIZE, drafts.size())))
                .toList();
    }
}