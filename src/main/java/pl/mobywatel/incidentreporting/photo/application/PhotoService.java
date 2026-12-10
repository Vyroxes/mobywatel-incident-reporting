package pl.mobywatel.incidentreporting.photo.application;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.notFound;

import pl.mobywatel.incidentreporting.classification.application.ClassificationFacade;
import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.photo.domain.ImageFormat;
import pl.mobywatel.incidentreporting.photo.domain.Photo;
import pl.mobywatel.incidentreporting.photo.domain.ProcessedImage;
import pl.mobywatel.incidentreporting.photo.infrastructure.ImageProcessingPort;
import pl.mobywatel.incidentreporting.photo.infrastructure.PhotoRepositoryPort;
import pl.mobywatel.incidentreporting.photo.infrastructure.PhotoStoragePort;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class PhotoService implements PhotoFacade {

    private static final String NOT_FOUND_KEY = "photo.not-found";

    private final ImageProcessingPort imageProcessing;
    private final PhotoStoragePort storage;
    private final PhotoRepositoryPort repository;
    private final ClassificationFacade classification;
    private final Clock clock;

    @Override
    public Photo upload(UploadPhotoCommand command) {
        ImageFormat.detect(command.content());
        return stored(imageProcessing.process(command.content()));
    }

    @Override
    public Resource content(String photoId) {
        return storage.load(photoId).orElseThrow(() -> notFound(NOT_FOUND_KEY));
    }

    @Override
    public Optional<CategorySuggestion> suggestCategory(String photoId) {
        var suggestion = classification.suggest(imageProcessing.process(readAll(content(photoId))).preview());
        suggestion.ifPresent(value -> repository.updateSuggestion(photoId, value));
        return suggestion;
    }

    private Photo stored(ProcessedImage image) {
        var photo = Photo.create(UUID.randomUUID().toString(), image, Instant.now(clock));
        storage.store(photo.id(), image.jpeg());
        insertOrDiscardFile(photo);
        return photo;
    }

    private void insertOrDiscardFile(Photo photo) {
        try {
            repository.insert(photo);
        } catch (RuntimeException e) {
            throw discarded(photo, e);
        }
    }

    private RuntimeException discarded(Photo photo, RuntimeException cause) {
        storage.delete(photo.id());
        return cause;
    }

    private static byte[] readAll(Resource resource) {
        try (var input = resource.getInputStream()) {
            return input.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}