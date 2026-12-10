package pl.mobywatel.incidentreporting.shared.client;

import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@Target(PARAMETER)
@Retention(RUNTIME)
@AuthenticationPrincipal(expression = CurrentClientId.AUTHORIZED_PARTY)
public @interface CurrentClientId {

    String AUTHORIZED_PARTY = "getClaimAsString('azp')";
}