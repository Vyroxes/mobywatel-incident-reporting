package pl.mobywatel.incidentreporting.photo.infrastructure.image;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import pl.mobywatel.incidentreporting.shared.domain.DomainException;
import pl.mobywatel.incidentreporting.shared.domain.GeoPointAssert;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.ExifDirectoryBase;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.util.HexFormat;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ImageIoProcessingAdapterTest {

    private static final double LATITUDE = 51.08;
    private static final double LONGITUDE = 20.78;

    private final ImageIoProcessingAdapter adapter =
            new ImageIoProcessingAdapter(new ImageProcessingProperties(2048, 0.85f));

    @Test
    void readsCoordinatesFromExif() {
        // given
        var original = ExifJpegFixture.jpegWithGps(LATITUDE, LONGITUDE, 64, 48);

        // when
        var processed = adapter.process(original);

        // then
        GeoPointAssert.assertThat(processed.embeddedLocation())
                .hasLatitude(LATITUDE)
                .hasLongitude(LONGITUDE);
    }

    @Test
    void storedJpegHasNoMetadataLeft() throws Exception {
        // given
        var original = ExifJpegFixture.jpegWithGps(LATITUDE, LONGITUDE, 64, 48);

        // when
        var processed = adapter.process(original);

        // then
        var metadata = ImageMetadataReader.readMetadata(new ByteArrayInputStream(processed.jpeg()));
        assertThat(metadata.getDirectoriesOfType(ExifDirectoryBase.class)).isEmpty();
    }

    @Test
    void scalesLargePhotosDown() {
        // given
        var original = ExifJpegFixture.plainJpeg(4000, 3000);

        // when
        var processed = adapter.process(original);

        // then
        assertThat(processed.width()).isEqualTo(2048);
    }

    @ParameterizedTest(name = "Case #{index}: {0}")
    @MethodSource("orientations")
    void turnsPhotoUprightAccordingToExif(String description, int orientation, int expectedWidth) {
        // given
        var original = ExifJpegFixture.jpegWithOrientation(orientation, 64, 48);

        // when
        var processed = adapter.process(original);

        // then
        assertThat(processed.width()).isEqualTo(expectedWidth);
    }

    static Stream<Arguments> orientations() {
        return Stream.of(
                arguments("upright photo keeps its width", exifOrientation(1), storedWidth(64)),
                arguments("upside-down photo keeps its width", exifOrientation(3), storedWidth(64)),
                arguments("photo rotated by 90 degrees swaps its sides", exifOrientation(6), storedWidth(48)),
                arguments("photo rotated by 270 degrees swaps its sides", exifOrientation(8), storedWidth(48))
        );
    }

    @Test
    void rejectsAFileWithOnlyAJpegSignature() {
        // given
        var content = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4};

        // when / then
        assertThatThrownBy(() -> adapter.process(content))
                .isInstanceOf(DomainException.class)
                .hasMessage("photo.unreadable");
    }

    @ParameterizedTest
    @CsvSource({"12001, 1", "1, 12001", "8000, 8000"})
    void rejectsOversizedDimensionsBeforeReadingPixelData(int width, int height) {
        var header = HexFormat.of().parseHex("89504e470d0a1a0a0000000d494844520000000000000000080200000000000000");
        var buffer = ByteBuffer.wrap(header);
        buffer.putInt(16, width).putInt(20, height);
        var crc = new CRC32();
        crc.update(header, 12, 17);
        buffer.putInt(29, (int) crc.getValue());

        assertThatThrownBy(() -> adapter.process(header))
                .isInstanceOf(DomainException.class)
                .hasMessage("photo.dimensions.too-large");
    }

    private static int exifOrientation(int value) {
        return value;
    }

    private static int storedWidth(int value) {
        return value;
    }
}