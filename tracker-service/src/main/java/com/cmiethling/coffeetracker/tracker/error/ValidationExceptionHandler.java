package com.cmiethling.coffeetracker.tracker.error;

import com.cmiethling.coffeetracker.api.model.FieldErrorDto;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;
import java.util.Objects;

// replaces Boot's default ProblemDetail handler, adds the invalid fields to 400 responses
@RestControllerAdvice
public class ValidationExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(final MethodArgumentNotValidException ex, final HttpHeaders headers, final HttpStatusCode status, final WebRequest request) {
        final var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDto(error.getField(), Objects.requireNonNullElse(error.getDefaultMessage(), "invalid")))
                .sorted(Comparator.comparing(FieldErrorDto::getField))
                .toList();
        final var body = ex.getBody();
        body.setDetail("Validation failed for " + errors.size() + " field(s)");
        body.setProperty("errors", errors); // FieldError in the spec
        return handleExceptionInternal(ex, body, headers, status, request);
    }
}
