package blackcloud.backend.delegation.application;

import blackcloud.backend.delegation.domain.CategoryCorrectionPreview;
import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.shared.domain.Category;
import blackcloud.backend.shared.domain.RoutingReason;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.delegation.domain.DelegationView;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;

public interface DelegationFacade {

    List<Delegation> delegate(String reportId, DelegationTarget target);

    void delegateToRegionalFallback(String reportId, RoutingReason reason);

    List<Delegation> delegationsOf(String reportId);

    Map<String, List<Delegation>> delegationsOf(Collection<String> reportIds);

    DelegationView view(String token);

    Resource photo(String token, boolean after);

    Delegation accept(String token);

    Delegation reject(String token, String reason);

    Delegation cancel(String token, String reason);

    CategoryCorrectionPreview previewCategory(String token, Category category);

    Delegation correctCategory(String token, Category previous, Category category, String institutionId, String reason);

    Delegation close(String token, byte[] afterPhoto);
}