package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.model.ConsumptionDto;
import com.cmiethling.coffeetracker.api.model.PersonDto;
import com.cmiethling.coffeetracker.events.BalanceLowEvent;
import com.cmiethling.coffeetracker.events.CoffeeConsumedEvent;
import com.cmiethling.coffeetracker.tracker.balance.BalanceProperties;
import com.cmiethling.coffeetracker.tracker.balance.BalanceService;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import com.cmiethling.coffeetracker.tracker.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsumptionService {

    private final ConsumptionRepository consumptionRepository;

    private final PersonService personService;

    private final ProductService productService;

    private final BalanceService balanceService;

    private final BalanceProperties balanceProperties;

    // events go to the OutboxWriter, which stores them in the same transaction
    private final ApplicationEventPublisher events;

    // injected instead of Instant.now(), so tests can fix the time
    private final Clock clock;

    public List<ConsumptionDto> list(final long personId) {
        this.personService.requireExists(personId);
        return this.consumptionRepository.findAllByPersonIdOrderByConsumedAtDescIdDesc(personId).stream().map(ConsumptionService::toDto).toList();
    }

    // books the product at its current price
    @Transactional
    public ConsumptionDto book(final long personId, final long productId) {
        final var person = this.personService.requireActive(personId);
        final var product = this.productService.get(productId);
        final var consumption = this.consumptionRepository.save(new Consumption(personId, productId, product.getName(), product.getPriceCents(), this.clock.instant()));
        this.events.publishEvent(new CoffeeConsumedEvent(Objects.requireNonNull(consumption.getId()), personId, consumption.getProductName(), consumption.getPriceCents(),
                consumption.getConsumedAt()));
        checkBalanceLow(person, consumption.getPriceCents());
        return toDto(consumption);
    }

    // only when this booking crosses the threshold, not on every further booking below it
    private void checkBalanceLow(final PersonDto person, final long priceCents) {
        final var threshold = this.balanceProperties.lowThresholdCents();
        final var after = this.balanceService.balanceCents(person.getId());
        final var before = after + priceCents;
        if (after < threshold && before >= threshold) {
            this.events.publishEvent(new BalanceLowEvent(person.getId(), person.getName(), after, threshold, this.clock.instant()));
        }
    }

    private static ConsumptionDto toDto(final Consumption consumption) {
        return new ConsumptionDto(Objects.requireNonNull(consumption.getId()), consumption.getPersonId(), consumption.getProductId(), consumption.getProductName(), consumption.getPriceCents(),
                consumption.getConsumedAt().atOffset(ZoneOffset.UTC));
    }
}
