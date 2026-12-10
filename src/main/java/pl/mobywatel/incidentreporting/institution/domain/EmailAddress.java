package pl.mobywatel.incidentreporting.institution.domain;

import static java.util.Locale.ROOT;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;

@UtilityClass
public class EmailAddress {

    private static final Pattern SYNTAX = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String DOMAIN_SEPARATOR = "@";
    private static final Pattern LIST_SEPARATOR = Pattern.compile("[\\s,;]+");

    public static Optional<String> normalized(String email) {
        var candidates = candidatesOf(email);
        return candidates.stream()
                .filter(EmailAddress::isValidSyntax)
                .findFirst()
                .or(() -> candidates.stream().findFirst());
    }

    public static boolean isValidSyntax(String email) {
        return email != null && SYNTAX.matcher(email).matches();
    }

    public static String domainOf(String email) {
        return email.substring(email.lastIndexOf(DOMAIN_SEPARATOR) + 1);
    }

    private static List<String> candidatesOf(String email) {
        return email == null ? List.of() : Arrays.stream(LIST_SEPARATOR.split(email.strip().toLowerCase(ROOT)))
                .filter(candidate -> !candidate.isEmpty())
                .toList();
    }
}