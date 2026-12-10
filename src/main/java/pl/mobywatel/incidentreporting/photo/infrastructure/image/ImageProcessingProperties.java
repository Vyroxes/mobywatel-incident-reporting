package pl.mobywatel.incidentreporting.photo.infrastructure.image;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(ImageProcessingProperties.PREFIX)
record ImageProcessingProperties(int maxDimension, float jpegQuality) {

    static final String PREFIX = "reports.photo";
}