package pl.mobywatel.incidentreporting.photo.domain;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import pl.mobywatel.incidentreporting.shared.domain.DomainException;
import org.junit.jupiter.api.Test;

class ImageFormatTest {

    @Test
    void recognisesJpegBySignature() {
        // given
        var content = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};

        // when
        var format = ImageFormat.detect(content);

        // then
        assertThat(format).isEqualTo(ImageFormat.JPEG);
    }

    @Test
    void rejectsATextFilePretendingToBeAPhoto() {
        // given
        var content = "<script>alert(1)</script>".getBytes(UTF_8);

        // when / then
        assertThatThrownBy(() -> ImageFormat.detect(content))
                .isInstanceOf(DomainException.class)
                .hasMessage("photo.format.unsupported");
    }

    @Test
    void rejectsAnEmptyFile() {
        // when / then
        assertThatThrownBy(() -> ImageFormat.detect(new byte[0]))
                .isInstanceOf(DomainException.class)
                .hasMessage("photo.file.empty");
    }
}