package pl.mobywatel.incidentreporting.photo.infrastructure.storage;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.notFound;

import pl.mobywatel.incidentreporting.photo.infrastructure.PhotoStoragePort;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class DiskPhotoStorageAdapter implements PhotoStoragePort {

    private static final String NOT_FOUND_KEY = "photo.not-found";
    private static final String EXTENSION = ".jpg";
    private static final String STORE_FAILED = "Cannot store photo %s";
    private static final String DELETE_FAILED_LOG = "Cannot delete photo file {}";

    private final PhotoStorageProperties properties;

    @Override
    public void store(String photoId, byte[] jpeg) {
        try {
            write(pathOf(photoId), jpeg);
        } catch (IOException e) {
            throw new UncheckedIOException(STORE_FAILED.formatted(photoId), e);
        }
    }

    @Override
    public Optional<Resource> load(String photoId) {
        var path = pathOf(photoId);
        return Files.isRegularFile(path) ? Optional.of(new FileSystemResource(path)) : Optional.empty();
    }

    @Override
    public void delete(String photoId) {
        deleteFile(pathOf(photoId));
    }

    private Path pathOf(String photoId) {
        var path = properties.storageDirectory().resolve(photoId + EXTENSION).normalize();
        if (!properties.storageDirectory().equals(path.getParent())) {
            throw notFound(NOT_FOUND_KEY);
        }
        return path;
    }

    private static void write(Path target, byte[] jpeg) throws IOException {
        Files.createDirectories(target.getParent());
        Files.write(target, jpeg);
    }

    private static void deleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn(DELETE_FAILED_LOG, path.getFileName(), e);
        }
    }
}