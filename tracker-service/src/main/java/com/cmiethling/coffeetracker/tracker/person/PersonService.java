package com.cmiethling.coffeetracker.tracker.person;

import com.cmiethling.coffeetracker.api.model.PersonDto;
import com.cmiethling.coffeetracker.tracker.error.NotFoundException;
import com.cmiethling.coffeetracker.tracker.error.PersonInactiveException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonService {

    private final PersonRepository personRepository;

    public List<PersonDto> list(final @Nullable Boolean active) {
        final var persons = active == null
                ? this.personRepository.findAllByOrderByName()
                : this.personRepository.findAllByActiveOrderByName(active);
        return persons.stream().map(PersonService::toDto).toList();
    }

    public PersonDto get(final long id) {
        return toDto(find(id));
    }

    @Transactional
    public PersonDto create(final String name) {
        return toDto(this.personRepository.save(new Person(name)));
    }

    // no save needed: the entity is managed, changes are written on commit
    @Transactional
    public void deactivate(final long id) {
        find(id).deactivate();
    }

    // idempotent: an active person simply stays active
    @Transactional
    public void reactivate(final long id) {
        find(id).reactivate();
    }

    // for other features: 404 if the person does not exist
    public void requireExists(final long id) {
        if (!this.personRepository.existsById(id)) throw new NotFoundException("Person", id);
    }

    // for bookings: 404 if unknown, 409 if deactivated; returns the person for callers that need the name
    public PersonDto requireActive(final long id) {
        final var person = find(id);
        if (!person.isActive()) {
            throw new PersonInactiveException(id);
        }
        return toDto(person);
    }

    private Person find(final long id) {
        return this.personRepository.findById(id).orElseThrow(() -> new NotFoundException("Person", id));
    }

    private static PersonDto toDto(final Person person) {
        return new PersonDto(Objects.requireNonNull(person.getId()), person.getName(), person.isActive());
    }
}
