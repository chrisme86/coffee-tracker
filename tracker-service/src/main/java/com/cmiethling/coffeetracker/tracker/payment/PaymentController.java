package com.cmiethling.coffeetracker.tracker.payment;

import com.cmiethling.coffeetracker.api.PaymentsApi;
import com.cmiethling.coffeetracker.api.model.Payment;
import com.cmiethling.coffeetracker.api.model.PaymentRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class PaymentController implements PaymentsApi {

    @Override
    public ResponseEntity<List<Payment>> listPayments(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<Payment> bookPayment(final Long personId, final PaymentRequest paymentRequest) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
