package blackcloud.backend.delegation.client.dto;

import static blackcloud.backend.shared.client.MultipartFiles.bytesOf;

import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record CloseDelegationRequest(@NotNull(message = AFTER_PHOTO_REQUIRED) MultipartFile file) {

    private static final String AFTER_PHOTO_REQUIRED = "{delegation.after-photo.required}";

    public byte[] content() {
        return bytesOf(file);
    }
}
