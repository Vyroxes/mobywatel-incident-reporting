package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;
import pl.mobywatel.incidentreporting.delegation.infrastructure.ElectronicDeliveryPort;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SimulatedElectronicDeliveryAdapter implements ElectronicDeliveryPort {

    private static final String SUBJECT_KEY = "subject.e-delivery";
    private static final String REFERENCE_PREFIX = "SIM-";

    private final JavaMailSender mailSender;
    private final DelegationMailProperties properties;
    private final DelegationMailTemplate template;
    private final DelegationMailValues values;

    @Override
    public String send(DelegationNotice notice) {
        mailSender.send(message(values.valuesOf(notice)));
        return REFERENCE_PREFIX + UUID.randomUUID();
    }

    private SimpleMailMessage message(Map<String, String> filled) {
        var message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(properties.electronicDeliveryMailbox());
        message.setSubject(template.subject(SUBJECT_KEY, filled));
        message.setText(template.text(filled));
        return message;
    }
}
