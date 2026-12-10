package pl.mobywatel.incidentreporting.shared.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import lombok.experimental.UtilityClass;
import org.springframework.web.multipart.MultipartFile;

@UtilityClass
public class MultipartFiles {

    public static byte[] bytesOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}