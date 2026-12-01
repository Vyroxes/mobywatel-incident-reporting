package blackcloud.backend.photo.infrastructure;

import blackcloud.backend.photo.domain.ProcessedImage;

public interface ImageProcessingPort {

    ProcessedImage process(byte[] original);
}
