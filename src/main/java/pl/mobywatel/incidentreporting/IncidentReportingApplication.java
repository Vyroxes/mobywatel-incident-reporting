package pl.mobywatel.incidentreporting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
class IncidentReportingApplication {

    static void main(String[] args) {
        SpringApplication.run(IncidentReportingApplication.class, args);
    }
}