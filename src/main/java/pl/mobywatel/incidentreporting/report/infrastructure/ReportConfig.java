package pl.mobywatel.incidentreporting.report.infrastructure;

import static java.nio.charset.StandardCharsets.UTF_8;

import pl.mobywatel.incidentreporting.report.domain.SubmissionLimit;
import pl.mobywatel.incidentreporting.report.domain.UserIdHasher;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReportConfig {

    private static final int MIN_PEPPER_LENGTH = 32;
    private static final String PEPPER_MISSING = "USER_ID_PEPPER must be set and at least 32 characters long";

    @Bean
    UserIdHasher userIdHasher(ReportProperties properties) {
        var pepper = properties.userIdPepper();
        if (pepper == null || pepper.length() < MIN_PEPPER_LENGTH) {
            throw new IllegalStateException(PEPPER_MISSING);
        }
        return new UserIdHasher(pepper.getBytes(UTF_8));
    }

    @Bean
    SubmissionLimit submissionLimit(ReportProperties properties, Clock clock) {
        return new SubmissionLimit(properties.submissionLimit(), properties.submissionWindow(), clock);
    }
}