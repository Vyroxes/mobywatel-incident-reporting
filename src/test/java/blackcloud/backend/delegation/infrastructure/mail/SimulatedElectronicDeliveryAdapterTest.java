package blackcloud.backend.delegation.infrastructure.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationNotice;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.delegation.domain.DeliveryChannel;
import blackcloud.backend.delegation.domain.DeliveryRoute;
import blackcloud.backend.institution.domain.Institution;
import blackcloud.backend.institution.domain.InstitutionDraft;
import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.institution.domain.InstitutionKind;
import blackcloud.backend.institution.domain.InstitutionLookup;
import blackcloud.backend.institution.domain.InstitutionSource;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.report.domain.ReportStatus;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.GeoPoint;
import blackcloud.backend.shared.domain.RoutingReason;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SimulatedElectronicDeliveryAdapterTest {

    private static final String ELECTRONIC_ADDRESS = "AE:PL-22750-91261-BRSFS-20";
    private static final String SIMULATED_INBOX = "e-doreczenia@localhost";
    private static final String MUNICIPALITY_NAME = "Urząd Miasta i Gminy w Suchedniowie";
    private static final Instant NOW = Instant.parse("2026-12-02T07:00:00Z");

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final DelegationMailTemplate template = DelegationMailTemplate.load();
    private final SimulatedElectronicDeliveryAdapter adapter = new SimulatedElectronicDeliveryAdapter(mailSender,
            new DelegationMailProperties("zgloszenia@localhost", "", SIMULATED_INBOX), template,
            new DelegationMailValues(template));

    @Test
    void deliversToTheSimulatedInboxNamingTheElectronicAddressInTheSubject() {
        // when
        adapter.send(noticeToMunicipality());

        // then
        var message = sentMessage();
        assertThat(message.getText()).contains("Miejsce: Suchedniów, Polska (51.080000, 20.780000)");
        assertThat(message)
                .extracting(SimpleMailMessage::getTo, SimpleMailMessage::getSubject)
                .containsExactly(new String[]{SIMULATED_INBOX}, "[e-Doręczenia → " + ELECTRONIC_ADDRESS
                        + "] Zgłoszenie ZGL-20261202-ABC123: zanieczyszczenie powietrza — sprawa dla: "
                        + MUNICIPALITY_NAME);
    }

    @Test
    void returnsAReferenceMarkedAsSimulated() {
        // when
        var reference = adapter.send(noticeToMunicipality());

        // then
        assertThat(reference).startsWith("SIM-");
    }

    private SimpleMailMessage sentMessage() {
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        return message.getValue();
    }

    private static DelegationNotice noticeToMunicipality() {
        var key = InstitutionKey.of(InstitutionKind.MUNICIPALITY, "261005");
        var institution = Institution.create("institution-id", new InstitutionDraft(key, MUNICIPALITY_NAME,
                "sekretariat@suchedniow.pl", ELECTRONIC_ADDRESS, InstitutionSource.FILE), NOW);
        var delegation = Delegation.create("delegation-id", "report-id",
                        DelegationTarget.recipient(InstitutionLookup.of(key), RoutingReason.AIR_POLLUTION),
                        institution, NOW.plus(Duration.ofDays(14)), NOW)
                .via(new DeliveryRoute(DeliveryChannel.E_DELIVERY, ELECTRONIC_ADDRESS));
        return new DelegationNotice(delegation, airPollutionReport(), "http://localhost/delegation.html?token=t",
                null);
    }

    private static Report airPollutionReport() {
        return new Report("report-id", "ZGL-20261202-ABC123", "mobywatel-backend", "user-hash", "key", "photo-id",
                null, GeoPoint.of(51.08, 20.78), "Suchedniów, Polska", Category.AIR, Category.AIR, ReportStatus.DELEGATED, NOW, NOW);
    }
}
