package com.cmiethling.coffeetracker.tracker.consumption;

import com.cmiethling.coffeetracker.api.ConsumptionsApi;
import com.cmiethling.coffeetracker.api.model.Consumption;
import com.cmiethling.coffeetracker.api.model.ConsumptionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class ConsumptionController implements ConsumptionsApi {

    @Override
    public ResponseEntity<List<Consumption>> listConsumptions(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Consumption> bookConsumption(final Long personId, final ConsumptionRequest consumptionRequest) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
