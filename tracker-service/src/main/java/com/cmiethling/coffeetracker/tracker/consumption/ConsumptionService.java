package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.model.ConsumptionDto;
import com.cmiethling.coffeetracker.tracker.person.PersonService;
import com.cmiethling.coffeetracker.tracker.product.ProductService;
import lombok.RequiredArgsConstructor;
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

    // injected instead of Instant.now(), so tests can fix the time
    private final Clock clock;

    public List<ConsumptionDto> list(final long personId) {
        this.personService.requireExists(personId);
        return this.consumptionRepository.findAllByPersonIdOrderByConsumedAtDescIdDesc(personId).stream().map(ConsumptionService::toDto).toList();
    }

    // books the product at its current price
    @Transactional
    public ConsumptionDto book(final long personId, final long productId) {
        this.personService.requireActive(personId);
        final var product = this.productService.get(productId);
        final var consumption = new Consumption(personId, productId, product.getName(), product.getPriceCents(), this.clock.instant());
        return toDto(this.consumptionRepository.save(consumption));
    }

    private static ConsumptionDto toDto(final Consumption consumption) {
        return new ConsumptionDto(Objects.requireNonNull(consumption.getId()), consumption.getPersonId(), consumption.getProductId(), consumption.getProductName(), consumption.getPriceCents(),
                consumption.getConsumedAt().atOffset(ZoneOffset.UTC));
    }
}
