package pl.mobywatel.incidentreporting;

import pl.mobywatel.incidentreporting.classification.infrastructure.CategoryClassifierPort;
import pl.mobywatel.incidentreporting.delegation.infrastructure.DelegationNotifierPort;
import pl.mobywatel.incidentreporting.delegation.infrastructure.ElectronicDeliveryPort;
import pl.mobywatel.incidentreporting.institution.infrastructure.EmailDomainCheckPort;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionDirectoryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.ForestRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.ParcelRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.ProtectedAreaRegistryPort;
import pl.mobywatel.incidentreporting.registry.infrastructure.RoadRegistryPort;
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