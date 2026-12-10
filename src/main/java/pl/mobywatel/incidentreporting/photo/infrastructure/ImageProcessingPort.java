package pl.mobywatel.incidentreporting.photo.infrastructure;

import pl.mobywatel.incidentreporting.photo.domain.ProcessedImage;

public interface ImageProcessingPort {

    ProcessedImage process(byte[] original);
}