package pl.mobywatel.incidentreporting.photo.infrastructure.image;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.invalid;
import static com.drew.metadata.exif.ExifDirectoryBase.TAG_ORIENTATION;
import static java.awt.Color.WHITE;
import static java.awt.RenderingHints.KEY_INTERPOLATION;
import static java.awt.RenderingHints.KEY_RENDERING;
import static java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR;
import static java.awt.RenderingHints.VALUE_RENDER_QUALITY;
import static java.awt.image.BufferedImage.TYPE_INT_RGB;
import static javax.imageio.ImageWriteParam.MODE_EXPLICIT;

import pl.mobywatel.incidentreporting.photo.domain.ProcessedImage;
import pl.mobywatel.incidentreporting.photo.infrastructure.ImageProcessingPort;
import pl.mobywatel.incidentreporting.shared.domain.GeoPoint;
import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.Metadata;
import com.drew.metadata.MetadataException;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.GpsDirectory;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class ImageIoProcessingAdapter implements ImageProcessingPort {

    private static final String UNREADABLE_KEY = "photo.unreadable";
    private static final String DIMENSIONS_TOO_LARGE_KEY = "photo.dimensions.too-large";
    private static final int MAX_INPUT_DIMENSION = 12_000;
    private static final long MAX_INPUT_PIXELS = 50_000_000;
    private static final String JPEG = "jpeg";
    private static final int PREVIEW_DIMENSION = 768;
    private static final float PREVIEW_QUALITY = 0.8f;
    private static final int NORMAL = 1;
    private static final int ROTATE_180 = 3;
    private static final int ROTATE_90_CW = 6;
    private static final int ROTATE_270_CW = 8;
    private static final String METADATA_FAILED_LOG = "Cannot read photo metadata: {}";

    private final ImageProcessingProperties properties;

    @Override
    public ProcessedImage process(byte[] original) {
        var image = decode(original);
        var metadata = metadataOf(original);
        var orientation = metadata.flatMap(ImageIoProcessingAdapter::orientationOf).orElse(NORMAL);
        var location = metadata.flatMap(ImageIoProcessingAdapter::locationOf).orElse(null);
        return processed(scaled(oriented(image, orientation), properties.maxDimension()), location);
    }

    private ProcessedImage processed(BufferedImage stored, GeoPoint location) {
        return new ProcessedImage(encode(stored, properties.jpegQuality()),
                encode(scaled(stored, PREVIEW_DIMENSION), PREVIEW_QUALITY), stored.getWidth(), stored.getHeight(),
                location);
    }

    private static Optional<Metadata> metadataOf(byte[] original) {
        try {
            return Optional.of(ImageMetadataReader.readMetadata(new ByteArrayInputStream(original)));
        } catch (ImageProcessingException | IOException e) {
            return metadataUnreadable(e);
        }
    }

    private static Optional<Metadata> metadataUnreadable(Exception e) {
        log.warn(METADATA_FAILED_LOG, e.getMessage());
        return Optional.empty();
    }

    private static Optional<GeoPoint> locationOf(Metadata metadata) {
        return Optional.ofNullable(metadata.getFirstDirectoryOfType(GpsDirectory.class))
                .map(GpsDirectory::getGeoLocation)
                .filter(location -> !location.isZero())
                .map(location -> GeoPoint.of(location.getLatitude(), location.getLongitude()));
    }

    private static Optional<Integer> orientationOf(Metadata metadata) {
        return Optional.ofNullable(metadata.getFirstDirectoryOfType(ExifIFD0Directory.class))
                .filter(directory -> directory.containsTag(TAG_ORIENTATION))
                .map(ImageIoProcessingAdapter::orientationTag);
    }

    private static int orientationTag(ExifIFD0Directory directory) {
        try {
            return directory.getInt(TAG_ORIENTATION);
        } catch (MetadataException e) {
            return NORMAL;
        }
    }

    private static BufferedImage decode(byte[] original) {
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(original))) {
            if (stream == null) {
                throw invalid(UNREADABLE_KEY);
            }
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw invalid(UNREADABLE_KEY);
            }
            var reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                validateDimensions(reader);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw invalid(UNREADABLE_KEY);
        }
    }

    private static void validateDimensions(ImageReader reader) throws IOException {
        var width = reader.getWidth(0);
        var height = reader.getHeight(0);
        if (width <= 0 || height <= 0) {
            throw invalid(UNREADABLE_KEY);
        }
        if (width > MAX_INPUT_DIMENSION || height > MAX_INPUT_DIMENSION || (long) width * height > MAX_INPUT_PIXELS) {
            throw invalid(DIMENSIONS_TOO_LARGE_KEY);
        }
    }

    private static BufferedImage oriented(BufferedImage image, int orientation) {
        return switch (orientation) {
            case ROTATE_90_CW -> rotated(image, 1);
            case ROTATE_180 -> rotated(image, 2);
            case ROTATE_270_CW -> rotated(image, 3);
            default -> image;
        };
    }

    private static BufferedImage rotated(BufferedImage image, int quarterTurns) {
        var swap = quarterTurns % 2 == 1;
        var width = swap ? image.getHeight() : image.getWidth();
        var height = swap ? image.getWidth() : image.getHeight();
        return draw(image, width, height, rotation(image, width, height, quarterTurns));
    }

    private static AffineTransform rotation(BufferedImage image, int width, int height, int quarterTurns) {
        var transform = AffineTransform.getTranslateInstance(width / 2.0, height / 2.0);
        transform.quadrantRotate(quarterTurns);
        transform.translate(-image.getWidth() / 2.0, -image.getHeight() / 2.0);
        return transform;
    }

    private static BufferedImage scaled(BufferedImage image, int maxDimension) {
        var longest = Math.max(image.getWidth(), image.getHeight());
        var factor = longest > maxDimension ? (double) maxDimension / longest : 1.0;
        var width = Math.max(1, (int) Math.round(image.getWidth() * factor));
        var height = Math.max(1, (int) Math.round(image.getHeight() * factor));
        return draw(image, width, height, AffineTransform.getScaleInstance(factor, factor));
    }

    private static BufferedImage draw(BufferedImage source, int width, int height, AffineTransform transform) {
        var target = new BufferedImage(width, height, TYPE_INT_RGB);
        paint(target.createGraphics(), source, transform, width, height);
        return target;
    }

    private static void paint(Graphics2D graphics, BufferedImage source, AffineTransform transform, int width,
            int height) {
        try {
            render(graphics, source, transform, width, height);
        } finally {
            graphics.dispose();
        }
    }

    private static void render(Graphics2D graphics, BufferedImage source, AffineTransform transform, int width,
            int height) {
        graphics.setRenderingHint(KEY_INTERPOLATION, VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(KEY_RENDERING, VALUE_RENDER_QUALITY);
        graphics.setColor(WHITE);
        graphics.fillRect(0, 0, width, height);
        graphics.drawImage(source, transform, null);
    }

    private static byte[] encode(BufferedImage image, float quality) {
        return encodeWith(ImageIO.getImageWritersByFormatName(JPEG).next(), image, quality);
    }

    private static byte[] encodeWith(ImageWriter writer, BufferedImage image, float quality) {
        try {
            return bytesOf(writer, image, quality);
        } finally {
            writer.dispose();
        }
    }

    private static byte[] bytesOf(ImageWriter writer, BufferedImage image, float quality) {
        var output = new ByteArrayOutputStream();
        writeTo(output, writer, image, quality);
        return output.toByteArray();
    }

    private static void writeTo(ByteArrayOutputStream output, ImageWriter writer, BufferedImage image,
            float quality) {
        try (var stream = ImageIO.createImageOutputStream(output)) {
            write(writer, stream, image, quality);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(ImageWriter writer, ImageOutputStream stream, BufferedImage image, float quality)
            throws IOException {
        writer.setOutput(stream);
        writer.write(null, new IIOImage(image, null, null), compression(writer, quality));
    }

    private static ImageWriteParam compression(ImageWriter writer, float quality) {
        var params = writer.getDefaultWriteParam();
        params.setCompressionMode(MODE_EXPLICIT);
        params.setCompressionQuality(quality);
        return params;
    }
}