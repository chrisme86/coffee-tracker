package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.tracker.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

// bookings, payments and balance together, as they depend on each other
class BookingApiIT extends ApiIntegrationTest {

    @Test
    void bookingKeepsThePriceAtBookingTime() {
        final var person = createPerson("Carla");
        final var product = createProduct("Espresso", 40);

        assertThat(book(person, product)).hasStatus(HttpStatus.CREATED);
        assertThat(this.mvc.put().uri("/products/{id}", product).contentType("application/json").content("{\"name\":\"Espresso\",\"priceCents\":70}")).hasStatus(HttpStatus.OK);
        assertThat(book(person, product)).hasStatus(HttpStatus.CREATED);

        // newest first: the second booking with the new price comes first
        final var list = this.mvc.get().uri("/persons/{id}/consumptions", person).exchange();
        assertThat(list).bodyJson().extractingPath("$[*].priceCents").asArray().containsExactly(70, 40);
    }

    @Test
    void balanceIsPaymentsMinusConsumptions() {
        final var person = createPerson("Dora");
        final var product = createProduct("Cappuccino", 60);
        book(person, product).exchange();
        book(person, product).exchange();
        postJson("/persons/" + person + "/payments", "{\"amountCents\":100}").exchange();

        final var balance = this.mvc.get().uri("/persons/{id}/balance", person).exchange();

        assertThat(balance).hasStatus(HttpStatus.OK);
        assertThat(balance).bodyJson().extractingPath("$.paidCents").isEqualTo(100);
        assertThat(balance).bodyJson().extractingPath("$.consumedCents").isEqualTo(120);
        assertThat(balance).bodyJson().extractingPath("$.balanceCents").isEqualTo(-20);
    }

    @Test
    void balanceWithoutBookingsIsZero() {
        final var person = createPerson("Emil");

        assertThat(this.mvc.get().uri("/persons/{id}/balance", person)).bodyJson().extractingPath("$.balanceCents").isEqualTo(0);
    }

    @Test
    void deactivatedPersonCannotBookOrPay() {
        final var person = createPerson("Finn");
        final var product = createProduct("Tea", 30);
        this.mvc.delete().uri("/persons/{id}", person).exchange();

        assertThat(book(person, product)).hasStatus(HttpStatus.CONFLICT).bodyJson().extractingPath("$.detail").isEqualTo("Person " + person + " is deactivated");
        assertThat(postJson("/persons/" + person + "/payments", "{\"amountCents\":100}")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void paymentOfZeroIsRejected() {
        final var person = createPerson("Greta");

        final var result = postJson("/persons/" + person + "/payments", "{\"amountCents\":0}").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("amountCents");
    }

    private MockMvcTester.MockMvcRequestBuilder book(final long person, final long product) {
        return postJson("/persons/" + person + "/consumptions", "{\"productId\":" + product + "}");
    }
}
