package pl.mobywatel.incidentreporting.registry.domain;

import lombok.experimental.StandardException;

@StandardException
public class RegistryUnavailableException extends RuntimeException {

    private static final String MESSAGE = "Registry %s did not answer: %s";

    public static RegistryUnavailableException noAnswer(Registry registry, String reason) {
        return new RegistryUnavailableException(MESSAGE.formatted(registry, reason));
    }

    public static RegistryUnavailableException noAnswer(Registry registry, Throwable cause) {
        return new RegistryUnavailableException(MESSAGE.formatted(registry, cause.getMessage()), cause);
    }
}