package pl.mobywatel.incidentreporting.shared.client;

import static java.nio.charset.StandardCharsets.UTF_8;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.resource.ResourceTransformerChain;
import org.springframework.web.servlet.resource.TransformedResource;

@Component
@ConditionalOnProperty("springdoc.swagger-ui.enabled")
class SwaggerGreetingTransformer extends SwaggerIndexPageTransformer {

    private static final String INDEX_PAGE = "index.html";
    private static final String BODY_END = "</body>";
    private static final String GREETING = """
            <style>
              .greeting { position: absolute; z-index: 9999; top: 79px; left: max(0px, 50% - 890px); height: 210px;
                pointer-events: none; animation: greeting 4s ease-in-out both; }
              @keyframes greeting {
                0%, 100% { opacity: 0; transform: translateX(-100%); }
                12%, 85% { opacity: 1; transform: none; }
              }
              @media (max-width: 1799px) {
                .greeting { top: 64px; left: max(20px, 50% - 710px); height: 124px; }
                .info .main { transition: padding-left .48s ease-in-out; }
              }
              @media (min-width: 600px) and (max-width: 1799px) and (prefers-reduced-motion: no-preference) {
                body:has(.greeting:not([hidden])) .info .main { padding-left: 110px; }
              }
              @media (max-width: 599px), (prefers-reduced-motion: reduce) { .greeting { display: none; } }
            </style>
            <img class="greeting" src="../hedgehog.webp" alt="" hidden
                 onload="this.hidden = false" onanimationend="this.remove()">
            """;

    SwaggerGreetingTransformer(
            SwaggerUiConfigProperties uiConfig, SwaggerUiOAuthProperties uiOAuth,
            SwaggerWelcomeCommon welcome, ObjectMapperProvider objectMapperProvider
    ) {
        super(uiConfig, uiOAuth, welcome, objectMapperProvider);
    }

    @Override
    public Resource transform(
            HttpServletRequest request, Resource resource, ResourceTransformerChain chain
    ) throws IOException {
        return INDEX_PAGE.equals(resource.getFilename())
                ? withGreeting(resource)
                : super.transform(request, resource, chain);
    }

    private static Resource withGreeting(Resource page) throws IOException {
        var html = page.getContentAsString(UTF_8).replace(BODY_END, GREETING + BODY_END);
        return new TransformedResource(page, html.getBytes(UTF_8));
    }
}
