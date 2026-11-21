package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.ConsumptionsApi;
import com.cmiethling.coffeetracker.api.model.ConsumptionDto;
import com.cmiethling.coffeetracker.api.model.ConsumptionRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
@RequiredArgsConstructor
public class ConsumptionController implements ConsumptionsApi {

    private final ConsumptionService consumptionService;

    @Override
    public ResponseEntity<List<ConsumptionDto>> listConsumptions(final Long personId) {
        return ResponseEntity.ok(this.consumptionService.list(personId));
    }

    // 201 without Location: a single booking has no URL of its own
    @Override
    public ResponseEntity<ConsumptionDto> bookConsumption(final Long personId, final ConsumptionRequestDto consumptionRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.consumptionService.book(personId, consumptionRequestDto.getProductId()));
    }
}
