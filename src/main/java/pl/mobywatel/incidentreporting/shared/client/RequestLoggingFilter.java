package pl.mobywatel.incidentreporting.shared.client;

import static pl.mobywatel.incidentreporting.shared.domain.Elapsed.millisSince;
import static org.springframework.core.Ordered.HIGHEST_PRECEDENCE;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.slf4j.event.Level;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

@Slf4j
@Component
@Order(HIGHEST_PRECEDENCE + 1)
class RequestLoggingFilter extends OncePerRequestFilter {

    private static final String REQUEST_LOG = "{} {} -> {} in {} ms from {}";
    private static final String API_PREFIX = "/api/";
    private static final String REPORTS_PREFIX = "/api/v1/reports";
    private static final String DELEGATIONS_PREFIX = "/api/delegations/";
    private static final String REDACTED_DELEGATION_PATH = DELEGATIONS_PREFIX + "[redacted]";
    private static final String PHOTO_SUFFIX = "/photo";
    private static final int FIRST_ERROR_STATUS = 400;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain
    ) throws ServletException, IOException {
        filterTimed(request, response, chain, System.nanoTime());
    }

    private static void filterTimed(HttpServletRequest request, HttpServletResponse response, FilterChain chain,
            long startedAt) throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } finally {
            logRequest(request, response, startedAt);
        }
    }

    private static void logRequest(HttpServletRequest request, HttpServletResponse response, long startedAt) {
        var level = isRoutineRead(request, response) ? Level.DEBUG : Level.INFO;
        log.atLevel(level).log(REQUEST_LOG, request.getMethod(), logPath(request), response.getStatus(),
                millisSince(startedAt), request.getRemoteAddr());
    }

    private static String logPath(HttpServletRequest request) {
        try {
            var path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
            return path.startsWith(DELEGATIONS_PREFIX) ? REDACTED_DELEGATION_PATH : request.getRequestURI();
        } catch (IllegalArgumentException e) {
            return "[invalid path]";
        }
    }

    private static boolean isRoutineRead(HttpServletRequest request, HttpServletResponse response) {
        var uri = request.getRequestURI();
        return HttpMethod.GET.matches(request.getMethod())
                && response.getStatus() < FIRST_ERROR_STATUS
                && (uri.startsWith(REPORTS_PREFIX) || uri.endsWith(PHOTO_SUFFIX) || !uri.startsWith(API_PREFIX));
    }
}