package pl.mobywatel.incidentreporting;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

class IncidentReportingApplicationTest extends AbstractIntegrationTest {

    @Autowired
    private ConfigurableApplicationContext context;

    @Test
    void contextStarts() {
        // when / then
        assertThat(context.isActive()).isTrue();
    }
}