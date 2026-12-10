package pl.mobywatel.incidentreporting.photo.infrastructure;

import java.util.Optional;
import org.springframework.core.io.Resource;

public interface PhotoStoragePort {

    void store(String photoId, byte[] jpeg);

    Optional<Resource> load(String photoId);

    void delete(String photoId);
}