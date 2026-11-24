package com.cmiethling.coffeetracker.tracker.balance;

import com.cmiethling.coffeetracker.api.model.BalanceDto;
import com.cmiethling.coffeetracker.tracker.consumption.ConsumptionRepository;
import com.cmiethling.coffeetracker.tracker.payment.PaymentRepository;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// balance is calculated from the bookings, not stored: nothing can drift apart
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BalanceService {

    private final PersonService personService;

    private final PaymentRepository paymentRepository;

    private final ConsumptionRepository consumptionRepository;

    public BalanceDto get(final long personId) {
        this.personService.requireExists(personId);
        final var paid = this.paymentRepository.sumAmountCentsByPersonId(personId);
        final var consumed = this.consumptionRepository.sumPriceCentsByPersonId(personId);
        return new BalanceDto(personId, paid, consumed, paid - consumed);
    }

    // only the balance, for callers that already checked the person
    public long balanceCents(final long personId) {
        return this.paymentRepository.sumAmountCentsByPersonId(personId) - this.consumptionRepository.sumPriceCentsByPersonId(personId);
    }
}
