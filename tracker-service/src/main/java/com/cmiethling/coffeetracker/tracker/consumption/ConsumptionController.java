package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.ConsumptionsApi;
import com.cmiethling.coffeetracker.api.model.ConsumptionDto;
import com.cmiethling.coffeetracker.api.model.ConsumptionRequestDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class ConsumptionController implements ConsumptionsApi {

    @Override
    public ResponseEntity<List<ConsumptionDto>> listConsumptions(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<ConsumptionDto> bookConsumption(final Long personId, final ConsumptionRequestDto consumptionRequestDto) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
