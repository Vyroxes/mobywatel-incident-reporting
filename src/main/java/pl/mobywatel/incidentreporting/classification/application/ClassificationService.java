package pl.mobywatel.incidentreporting.classification.application;

import static pl.mobywatel.incidentreporting.shared.domain.Elapsed.millisSince;
import static pl.mobywatel.incidentreporting.shared.infrastructure.Executors.LOOKUP;
import static java.lang.System.nanoTime;
import static java.util.Objects.requireNonNull;
import static java.util.Optional.empty;
import static java.util.concurrent.CompletableFuture.supplyAsync;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.classification.domain.ClassificationTimeout;
import pl.mobywatel.incidentreporting.classification.infrastructure.CategoryClassifierPort;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class ClassificationService implements ClassificationFacade {

    private static final String SUGGESTED_LOG = "AI suggested {} ({}) in {} ms";
    private static final String NO_PROBLEM = "no problem visible";
    private static final String NO_SUGGESTION_LOG = "AI gave no suggestion after {} ms";
    private static final String TIMEOUT_LOG = "AI did not answer within {}";
    private static final String FAILED_LOG = "AI classification failed";

    private final CategoryClassifierPort classifier;
    @Qualifier(LOOKUP)
    private final AsyncTaskExecutor executor;
    private final ClassificationTimeout timeout;

    @Override
    public Optional<CategorySuggestion> suggest(byte[] jpegPreview) {
        var startedAt = nanoTime();
        return awaited(supplyAsync(() -> classified(jpegPreview, startedAt), executor));
    }

    private Optional<CategorySuggestion> classified(byte[] jpegPreview, long startedAt) {
        var suggestion = classifier.classify(jpegPreview);
        suggestion.ifPresentOrElse(value -> logSuggested(value, startedAt), () -> logNoSuggestion(startedAt));
        return suggestion;
    }

    private Optional<CategorySuggestion> awaited(CompletableFuture<Optional<CategorySuggestion>> classification) {
        return classification.orTimeout(timeout.value().toMillis(), MILLISECONDS)
                .exceptionally(this::failed)
                .join();
    }

    private Optional<CategorySuggestion> failed(Throwable error) {
        if (requireNonNull(error) instanceof TimeoutException) {
            log.warn(TIMEOUT_LOG, timeout.value());
        } else {
            log.warn(FAILED_LOG, error);
        }
        return empty();
    }

    private static void logSuggested(CategorySuggestion suggestion, long startedAt) {
        log.info(SUGGESTED_LOG, suggestion.showsProblem() ? suggestion.category() : NO_PROBLEM,
                suggestion.confidence(), millisSince(startedAt));
    }

    private static void logNoSuggestion(long startedAt) {
        log.info(NO_SUGGESTION_LOG, millisSince(startedAt));
    }
}