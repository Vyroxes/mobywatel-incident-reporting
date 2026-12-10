package pl.mobywatel.incidentreporting.institution.domain;

import static java.util.Locale.ROOT;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ElectronicDeliveryAddress {

    private static final Pattern SYNTAX = Pattern.compile("^AE:PL-\\d{5}-\\d{5}-[A-Z]{5}-\\d{2}$");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern LIST_SEPARATOR = Pattern.compile("[,;]");

    public static Optional<String> normalized(String address) {
        return address == null ? Optional.empty() : Arrays.stream(LIST_SEPARATOR.split(compacted(address)))
                .filter(ElectronicDeliveryAddress::isValid)
                .findFirst();
    }

    public static boolean isValid(String address) {
        return address != null && SYNTAX.matcher(address).matches();
    }

    private static String compacted(String address) {
        return WHITESPACE.matcher(address).replaceAll("").toUpperCase(ROOT);
    }
}
