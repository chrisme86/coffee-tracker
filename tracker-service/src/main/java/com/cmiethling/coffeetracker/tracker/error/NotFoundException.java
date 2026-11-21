package com.cmiethling.coffeetracker.tracker.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

// Spring MVC turns ErrorResponseException into a ProblemDetail response with this status
public class NotFoundException extends ErrorResponseException {

    public NotFoundException(final String type, final long id) {
        super(HttpStatus.NOT_FOUND, ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, type + " " + id + " not found"), null);
    }
}
