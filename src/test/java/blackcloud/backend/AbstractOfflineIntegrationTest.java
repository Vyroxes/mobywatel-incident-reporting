package blackcloud.backend;

import blackcloud.backend.classification.infrastructure.CategoryClassifierPort;
import blackcloud.backend.delegation.infrastructure.DelegationNotifierPort;
import blackcloud.backend.delegation.infrastructure.ElectronicDeliveryPort;
import blackcloud.backend.institution.infrastructure.EmailDomainCheckPort;
import blackcloud.backend.institution.infrastructure.InstitutionDirectoryPort;
import blackcloud.backend.registry.infrastructure.ForestRegistryPort;
import blackcloud.backend.registry.infrastructure.ParcelRegistryPort;
import blackcloud.backend.registry.infrastructure.ProtectedAreaRegistryPort;
import blackcloud.backend.registry.infrastructure.RoadRegistryPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

public abstract class AbstractOfflineIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    protected CategoryClassifierPort classifier;

    @MockitoBean
    protected ParcelRegistryPort parcels;

    @MockitoBean
    protected ForestRegistryPort forests;

    @MockitoBean
    protected ProtectedAreaRegistryPort protectedAreas;

    @MockitoBean
    protected RoadRegistryPort roads;

    @MockitoBean
    protected DelegationNotifierPort notifier;

    @MockitoBean
    protected ElectronicDeliveryPort electronicDelivery;

    @MockitoBean
    protected InstitutionDirectoryPort institutionDirectory;

    @MockitoBean
    protected EmailDomainCheckPort emailDomainCheck;
}