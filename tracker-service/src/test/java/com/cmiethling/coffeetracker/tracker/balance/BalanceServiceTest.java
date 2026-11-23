package com.cmiethling.coffeetracker.tracker.balance;

import com.cmiethling.coffeetracker.tracker.consumption.ConsumptionRepository;
import com.cmiethling.coffeetracker.tracker.error.NotFoundException;
import com.cmiethling.coffeetracker.tracker.payment.PaymentRepository;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    @Mock
    private PersonService personService;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ConsumptionRepository consumptionRepository;

    // all collaborators are mocks, so Mockito can create the service via its constructor
    @InjectMocks
    private BalanceService balanceService;

    @Test
    void balanceIsPaidMinusConsumed() {
        when(this.paymentRepository.sumAmountCentsByPersonId(1)).thenReturn(1000L);
        when(this.consumptionRepository.sumPriceCentsByPersonId(1)).thenReturn(1250L);

        final var balance = this.balanceService.get(1);

        assertThat(balance.getPaidCents()).isEqualTo(1000);
        assertThat(balance.getConsumedCents()).isEqualTo(1250);
        assertThat(balance.getBalanceCents()).isEqualTo(-250);
    }

    @Test
    void balanceOfUnknownPersonIsNotFound() {
        doThrow(new NotFoundException("Person", 99)).when(this.personService).requireExists(99);

        assertThatThrownBy(() -> this.balanceService.get(99)).isInstanceOf(NotFoundException.class).hasMessageContaining("Person 99 not found");
    }
}
