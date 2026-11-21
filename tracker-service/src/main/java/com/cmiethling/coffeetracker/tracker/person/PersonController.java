package com.cmiethling.coffeetracker.tracker.person;

import com.cmiethling.coffeetracker.api.PersonsApi;
import com.cmiethling.coffeetracker.api.model.BalanceDto;
import com.cmiethling.coffeetracker.api.model.PersonDto;
import com.cmiethling.coffeetracker.api.model.PersonRequestDto;
import com.cmiethling.coffeetracker.tracker.balance.BalanceService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
@RequiredArgsConstructor
public class PersonController implements PersonsApi {

    private final PersonService personService;

    private final BalanceService balanceService;

    @Override
    public ResponseEntity<List<PersonDto>> listPersons(final @Nullable Boolean active) {
        return ResponseEntity.ok(this.personService.list(active));
    }

    // 201 with Location header pointing to the new person
    @Override
    public ResponseEntity<PersonDto> createPerson(final PersonRequestDto personRequestDto) {
        final var person = this.personService.create(personRequestDto.getName());
        final var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(person.getId()).toUri();
        return ResponseEntity.created(location).body(person);
    }

    @Override
    public ResponseEntity<PersonDto> getPerson(final Long personId) {
        return ResponseEntity.ok(this.personService.get(personId));
    }

    @Override
    public ResponseEntity<Void> deactivatePerson(final Long personId) {
        this.personService.deactivate(personId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> reactivatePerson(final Long personId) {
        this.personService.reactivate(personId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<BalanceDto> getBalance(final Long personId) {
        return ResponseEntity.ok(this.balanceService.get(personId));
    }
}
