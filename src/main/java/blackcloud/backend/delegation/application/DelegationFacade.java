package blackcloud.backend.delegation.application;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.delegation.domain.DelegationView;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;

public interface DelegationFacade {

    List<Delegation> delegate(String reportId, DelegationTarget target);

    List<Delegation> delegationsOf(String reportId);

    Map<String, List<Delegation>> delegationsOf(Collection<String> reportIds);

    DelegationView view(String token);

    Resource photo(String token, boolean after);

    Delegation accept(String token);

    Delegation reject(String token, String reason);

    Delegation cancel(String token, String reason);

    Delegation close(String token, byte[] afterPhoto);
}