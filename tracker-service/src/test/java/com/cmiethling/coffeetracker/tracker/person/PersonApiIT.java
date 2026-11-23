package com.cmiethling.coffeetracker.tracker.person;

import com.cmiethling.coffeetracker.tracker.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

class PersonApiIT extends ApiIntegrationTest {

    @Test
    void createReturns201WithLocationOfTheNewPerson() {
        final var result = postJson("/persons", "{\"name\":\"Anna\"}").exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().hasHeaderSatisfying("Location", values -> assertThat(values.getFirst()).matches(".*/persons/\\d+"));
        assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("Anna");
        assertThat(result).bodyJson().extractingPath("$.active").isEqualTo(true);
    }

    // guards against the readOnly trap: without @Transactional on deactivate the change would silently get lost
    @Test
    void deactivateIsStoredAndReactivateUndoesIt() {
        final var id = createPerson("Ben");

        assertThat(this.mvc.delete().uri("/persons/{id}", id)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(this.mvc.get().uri("/persons/{id}", id)).bodyJson().extractingPath("$.active").isEqualTo(false);

        assertThat(this.mvc.post().uri("/persons/{id}/reactivate", id)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(this.mvc.get().uri("/persons/{id}", id)).bodyJson().extractingPath("$.active").isEqualTo(true);
    }

    @Test
    void unknownPersonIsProblemDetail404() {
        final var result = this.mvc.get().uri("/persons/{id}", 999_999).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Person 999999 not found");
    }

    @Test
    void validationErrorListsTheInvalidField() {
        final var result = postJson("/persons", "{\"name\":\"\"}").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("name");
    }
}
