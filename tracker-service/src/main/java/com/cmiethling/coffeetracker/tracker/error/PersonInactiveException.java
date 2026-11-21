package com.cmiethling.coffeetracker.tracker.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

// 409: the request is valid, but conflicts with the current state of the person
public class PersonInactiveException extends ErrorResponseException {

    public PersonInactiveException(final long personId) {
        super(HttpStatus.CONFLICT, ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Person " + personId + " is deactivated"), null);
    }
}
