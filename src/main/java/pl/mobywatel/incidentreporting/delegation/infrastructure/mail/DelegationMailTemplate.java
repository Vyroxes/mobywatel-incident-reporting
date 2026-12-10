package pl.mobywatel.incidentreporting.delegation.infrastructure.mail;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.core.io.support.PropertiesLoaderUtils.loadProperties;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Properties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;

record DelegationMailTemplate(String body, Properties labels) {

    private static final String TEMPLATE = "mail/delegation.txt";
    private static final String LABELS = "mail/labels.properties";
    private static final String PLACEHOLDER = "{%s}";

    static DelegationMailTemplate load() {
        try {
            return new DelegationMailTemplate(readTemplate(), readLabels());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String readTemplate() throws IOException {
        return new ClassPathResource(TEMPLATE).getContentAsString(UTF_8);
    }

    private static Properties readLabels() throws IOException {
        return loadProperties(new EncodedResource(new ClassPathResource(LABELS), UTF_8));
    }

    String label(String key) {
        return labels.getProperty(key, key);
    }

    String subject(String key, Map<String, String> values) {
        return fill(label(key), values);
    }

    String text(Map<String, String> values) {
        return fill(body, values);
    }

    private static String fill(String text, Map<String, String> values) {
        var result = text;
        for (var entry : values.entrySet()) {
            result = result.replace(PLACEHOLDER.formatted(entry.getKey()), entry.getValue());
        }
        return result;
    }
}