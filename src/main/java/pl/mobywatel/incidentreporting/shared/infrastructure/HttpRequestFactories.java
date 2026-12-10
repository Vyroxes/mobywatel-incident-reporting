package pl.mobywatel.incidentreporting.shared.infrastructure;

import static java.net.http.HttpClient.Redirect.NORMAL;

import java.net.http.HttpClient;
import java.time.Duration;
import lombok.experimental.UtilityClass;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@UtilityClass
public class HttpRequestFactories {

    public static ClientHttpRequestFactory withTimeout(Duration timeout) {
        var client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(NORMAL).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(timeout);
        return factory;
    }
}