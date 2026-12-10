package pl.mobywatel.incidentreporting.photo.domain;

import static pl.mobywatel.incidentreporting.shared.domain.DomainException.invalid;

import java.util.Arrays;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum ImageFormat {
    JPEG(new int[]{0xFF, 0xD8, 0xFF}),
    PNG(new int[]{0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}),
    ;

    private static final String EMPTY_KEY = "photo.file.empty";
    private static final String UNSUPPORTED_KEY = "photo.format.unsupported";

    private final int[] signature;

    public static ImageFormat detect(byte[] content) {
        requireContent(content);
        return Arrays.stream(values())
                .filter(format -> format.matches(content))
                .findFirst()
                .orElseThrow(() -> invalid(UNSUPPORTED_KEY));
    }

    private static void requireContent(byte[] content) {
        if (content == null || content.length == 0) {
            throw invalid(EMPTY_KEY);
        }
    }

    private boolean matches(byte[] content) {
        return content.length >= signature.length
                && IntStream.range(0, signature.length).allMatch(i -> (content[i] & 0xFF) == signature[i]);
    }
}