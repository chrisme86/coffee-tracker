package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.model.PersonDto;
import com.cmiethling.coffeetracker.api.model.ProductDto;
import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.tracker.balance.BalanceProperties;
import com.cmiethling.coffeetracker.tracker.balance.BalanceService;
import com.cmiethling.coffeetracker.tracker.error.NotFoundException;
import com.cmiethling.coffeetracker.tracker.error.PersonInactiveException;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import com.cmiethling.coffeetracker.tracker.product.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// unit test: only the service logic, collaborators are mocks, no Spring context, no database
@ExtendWith(MockitoExtension.class)
class ConsumptionServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-23T08:15:00Z");

    private static final PersonDto ANNA = new PersonDto(1L, "Anna", true);

    @Mock
    private ConsumptionRepository consumptionRepository;

    @Mock
    private PersonService personService;

    @Mock
    private ProductService productService;

    @Mock
    private BalanceService balanceService;

    @Mock
    private ApplicationEventPublisher events;

    private ConsumptionService consumptionService;

    @BeforeEach
    void setUp() {
        // fixed clock: the booking time is known exactly; threshold -5.00 EUR as in application.yaml
        this.consumptionService = new ConsumptionService(this.consumptionRepository, this.personService, this.productService, this.balanceService, new BalanceProperties(-500),
                this.events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void bookStoresNameAndPriceOfTheProductAtBookingTime() {
        givenAnnaBooksEspressoFor40();

        final var booked = this.consumptionService.book(1, 7);

        final var saved = ArgumentCaptor.forClass(Consumption.class);
        verify(this.consumptionRepository).save(saved.capture());
        assertThat(saved.getValue().getProductName()).isEqualTo("Espresso");
        assertThat(saved.getValue().getPriceCents()).isEqualTo(40);
        assertThat(saved.getValue().getConsumedAt()).isEqualTo(NOW);
        assertThat(booked.getPriceCents()).isEqualTo(40);
        assertThat(booked.getConsumedAt()).isEqualTo(OffsetDateTime.of(2026, 11, 23, 8, 15, 0, 0, ZoneOffset.UTC));
    }

    @Test
    void bookPublishesCoffeeConsumed() {
        givenAnnaBooksEspressoFor40();

        this.consumptionService.book(1, 7);

        // the balance mock returns 0, so no BalanceLow: exactly one event
        final var published = ArgumentCaptor.forClass(Object.class);
        verify(this.events).publishEvent(published.capture());
        assertThat(published.getValue()).isEqualTo(new CoffeeConsumedEvent(1L, 1L, "Espresso", 40, NOW));
    }

    @Test
    void bookThatCrossesTheThresholdPublishesBalanceLow() {
        givenAnnaBooksEspressoFor40();
        // -470 before the booking, -510 after it
        when(this.balanceService.balanceCents(1)).thenReturn(-510L);

        this.consumptionService.book(1, 7);

        final var published = ArgumentCaptor.forClass(Object.class);
        verify(this.events, times(2)).publishEvent(published.capture());
        assertThat(published.getAllValues().getLast()).isEqualTo(new BalanceLowEvent(1L, "Anna", -510, -500, NOW));
    }

    @Test
    void bookAlreadyBelowTheThresholdPublishesNoFurtherBalanceLow() {
        givenAnnaBooksEspressoFor40();
        // -560 before the booking: the warning was already sent when it crossed -500
        when(this.balanceService.balanceCents(1)).thenReturn(-600L);

        this.consumptionService.book(1, 7);

        verify(this.events, never()).publishEvent(any(BalanceLowEvent.class));
    }

    @Test
    void bookForDeactivatedPersonSavesNothing() {
        doThrow(new PersonInactiveException(1)).when(this.personService).requireActive(1);

        assertThatThrownBy(() -> this.consumptionService.book(1, 7)).isInstanceOf(PersonInactiveException.class);
        verify(this.consumptionRepository, never()).save(any());
        verifyNoInteractions(this.events);
    }

    @Test
    void bookUnknownProductSavesNothing() {
        when(this.productService.get(99)).thenThrow(new NotFoundException("Product", 99));

        assertThatThrownBy(() -> this.consumptionService.book(1, 99)).isInstanceOf(NotFoundException.class);
        verify(this.consumptionRepository, never()).save(any());
    }

    private void givenAnnaBooksEspressoFor40() {
        when(this.personService.requireActive(1)).thenReturn(ANNA);
        when(this.productService.get(7)).thenReturn(new ProductDto(7L, "Espresso", 40));
        when(this.consumptionRepository.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
    }

    // the database would assign the id, here we set it like Hibernate does via reflection
    private static Consumption withId(final Consumption consumption) {
        ReflectionTestUtils.setField(consumption, "id", 1L);
        return consumption;
    }
}
