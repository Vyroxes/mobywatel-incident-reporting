package blackcloud.backend.delegation.application;

import static blackcloud.backend.shared.domain.DomainException.notFound;

import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.delegation.domain.DelegationView;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
class DelegationStub implements DelegationFacade {

    private static final String NOT_FOUND_KEY = "delegation.not-found";

    @Override
    public List<Delegation> delegate(String reportId, DelegationTarget target) {
        return List.of();
    }

    @Override
    public List<Delegation> delegationsOf(String reportId) {
        return List.of();
    }

    @Override
    public Map<String, List<Delegation>> delegationsOf(Collection<String> reportIds) {
        return Map.of();
    }

    @Override
    public DelegationView view(String token) {
        throw notFound(NOT_FOUND_KEY);
    }

    @Override
    public Resource photo(String token, boolean after) {
        throw notFound(NOT_FOUND_KEY);
    }

    @Override
    public Delegation accept(String token) {
        throw notFound(NOT_FOUND_KEY);
    }

    @Override
    public Delegation reject(String token, String reason) {
        throw notFound(NOT_FOUND_KEY);
    }

    @Override
    public Delegation close(String token, byte[] afterPhoto) {
        throw notFound(NOT_FOUND_KEY);
    }
}
