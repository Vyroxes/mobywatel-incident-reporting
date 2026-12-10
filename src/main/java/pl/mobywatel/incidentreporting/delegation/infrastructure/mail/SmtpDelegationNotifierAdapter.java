package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;
import pl.mobywatel.incidentreporting.delegation.infrastructure.DelegationNotifierPort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SmtpDelegationNotifierAdapter implements DelegationNotifierPort {

    private static final String SUBJECT_KEY = "subject";
    private static final String REDIRECTED_SUBJECT_KEY = "subject.redirected";

    private final JavaMailSender mailSender;
    private final DelegationMailProperties properties;
    private final DelegationMailTemplate template;
    private final DelegationMailValues values;

    @Override
    public void notify(DelegationNotice notice) {
        mailSender.send(message(notice.delegation().address(), values.valuesOf(notice)));
    }

    private SimpleMailMessage message(String recipient, Map<String, String> filled) {
        var message = addressed(recipient);
        message.setSubject(template.subject(subjectKey(), filled));
        message.setText(template.text(filled));
        return message;
    }

    private SimpleMailMessage addressed(String recipient) {
        var message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(properties.redirect().orElse(recipient));
        return message;
    }

    private String subjectKey() {
        return properties.redirect().isPresent() ? REDIRECTED_SUBJECT_KEY : SUBJECT_KEY;
    }
}