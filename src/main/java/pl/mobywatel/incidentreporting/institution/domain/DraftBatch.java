package pl.mobywatel.incidentreporting.institution.domain;

import static pl.mobywatel.incidentreporting.institution.domain.UpsertOutcome.CREATED;
import static pl.mobywatel.incidentreporting.institution.domain.UpsertOutcome.UPDATED;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public record DraftBatch(List<InstitutionDraft> drafts, Map<InstitutionKey, Institution> existing) {

    public List<Institution> created(Supplier<String> ids, Instant now) {
        return drafts.stream()
                .filter(draft -> !existing.containsKey(draft.key()))
                .map(draft -> Institution.create(ids.get(), draft, now))
                .toList();
    }

    public List<Institution> updated(Instant now) {
        return drafts.stream()
                .filter(draft -> outcomeOf(draft) == UPDATED)
                .map(draft -> existing.get(draft.key()).overwrittenBy(draft, now))
                .toList();
    }

    public ImportSummary summary(InstitutionSource source) {
        return drafts.stream()
                .map(this::outcomeOf)
                .reduce(ImportSummary.empty(source), ImportSummary::with, ImportSummary::plus);
    }

    private UpsertOutcome outcomeOf(InstitutionDraft draft) {
        var current = existing.get(draft.key());
        return current == null ? CREATED : current.outcomeOf(draft);
    }
}