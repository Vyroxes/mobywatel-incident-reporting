package blackcloud.backend;

import blackcloud.backend.classification.infrastructure.CategoryClassifierPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

public abstract class AbstractOfflineIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    protected CategoryClassifierPort classifier;
}
