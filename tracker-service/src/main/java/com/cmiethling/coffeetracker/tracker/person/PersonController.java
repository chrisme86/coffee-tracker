package com.cmiethling.coffeetracker.tracker.person;

import com.cmiethling.coffeetracker.api.PersonsApi;
import com.cmiethling.coffeetracker.api.model.Balance;
import com.cmiethling.coffeetracker.api.model.Person;
import com.cmiethling.coffeetracker.api.model.PersonRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class PersonController implements PersonsApi {

    @Override
    public ResponseEntity<List<Person>> listPersons(final @Nullable Boolean active) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Person> createPerson(final PersonRequest personRequest) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Person> getPerson(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Void> deactivatePerson(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Balance> getBalance(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
