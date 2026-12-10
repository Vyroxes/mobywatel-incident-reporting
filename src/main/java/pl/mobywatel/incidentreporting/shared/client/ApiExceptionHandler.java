package pl.mobywatel.incidentreporting.shared.client;

import static org.springframework.http.HttpHeaders.RETRY_AFTER;
import static org.springframework.http.ProblemDetail.forStatusAndDetail;

import pl.mobywatel.incidentreporting.shared.domain.DomainException;
import pl.mobywatel.incidentreporting.shared.domain.ErrorReason;
import jakarta.validation.ConstraintViolationException;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
@RequiredArgsConstructor
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_REQUEST_KEY = "request.invalid";
    private static final String UNREADABLE_REQUEST_KEY = "request.unreadable";
    private static final String FILE_TOO_LARGE_KEY = "photo.file.too-large";
    private static final String RETRY_AFTER_SECONDS = "300";

    private final MessageSource messages;

    @ExceptionHandler(DomainException.class)
    ResponseEntity<Object> handleDomainException(DomainException ex, Locale locale) {
        var status = status(ex.reason());
        return ResponseEntity.status(status).headers(headers(ex.reason()))
                .body(forStatusAndDetail(status, message(ex.messageKey(), locale)));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, Locale locale) {
        return badRequest(message(INVALID_REQUEST_KEY, locale));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request
    ) {
        return badRequest(firstValidationMessage(ex)
                .orElseGet(() -> message(INVALID_REQUEST_KEY, request.getLocale())));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            WebRequest request
    ) {
        return badRequest(message(UNREADABLE_REQUEST_KEY, request.getLocale()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            @NonNull HandlerMethodValidationException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            WebRequest request
    ) {
        return badRequest(message(INVALID_REQUEST_KEY, request.getLocale()));
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            @NonNull MaxUploadSizeExceededException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            WebRequest request
    ) {
        return problem(HttpStatus.CONTENT_TOO_LARGE, message(FILE_TOO_LARGE_KEY, request.getLocale()));
    }

    private static Optional<String> firstValidationMessage(MethodArgumentNotValidException ex) {
        return ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .filter(error -> !error.isBindingFailure())
                .map(MessageSourceResolvable::getDefaultMessage);
    }

    private static ResponseEntity<Object> badRequest(String detail) {
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    private static ResponseEntity<Object> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(forStatusAndDetail(status, detail));
    }

    private static HttpStatus status(ErrorReason reason) {
        return switch (reason) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INVALID -> HttpStatus.BAD_REQUEST;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case TOO_MANY_REQUESTS -> HttpStatus.TOO_MANY_REQUESTS;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }

    private static HttpHeaders headers(ErrorReason reason) {
        return switch (reason) {
            case TOO_MANY_REQUESTS -> retryAfter();
            default -> new HttpHeaders();
        };
    }

    private static HttpHeaders retryAfter() {
        var headers = new HttpHeaders();
        headers.set(RETRY_AFTER, RETRY_AFTER_SECONDS);
        return headers;
    }

    private String message(String key, Locale locale) {
        return messages.getMessage(key, null, locale);
    }
}