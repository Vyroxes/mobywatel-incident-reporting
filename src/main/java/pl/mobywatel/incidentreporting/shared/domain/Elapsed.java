package pl.mobywatel.incidentreporting.shared.domain;

import static java.util.concurrent.TimeUnit.NANOSECONDS;

import lombok.experimental.UtilityClass;

@UtilityClass
public class Elapsed {

    public static long millisSince(long startedAtNanos) {
        return NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
    }
}