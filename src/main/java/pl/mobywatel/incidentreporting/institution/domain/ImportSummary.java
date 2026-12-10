package pl.mobywatel.incidentreporting.institution.domain;

public record ImportSummary(InstitutionSource source, int created, int updated, int unchanged, int skipped) {

    public static ImportSummary empty(InstitutionSource source) {
        return new ImportSummary(source, 0, 0, 0, 0);
    }

    public ImportSummary plus(ImportSummary other) {
        return new ImportSummary(source, created + other.created, updated + other.updated,
                unchanged + other.unchanged, skipped + other.skipped);
    }

    public ImportSummary with(UpsertOutcome outcome) {
        return switch (outcome) {
            case CREATED -> new ImportSummary(source, created + 1, updated, unchanged, skipped);
            case UPDATED -> new ImportSummary(source, created, updated + 1, unchanged, skipped);
            case UNCHANGED -> new ImportSummary(source, created, updated, unchanged + 1, skipped);
            case SKIPPED -> new ImportSummary(source, created, updated, unchanged, skipped + 1);
        };
    }
}