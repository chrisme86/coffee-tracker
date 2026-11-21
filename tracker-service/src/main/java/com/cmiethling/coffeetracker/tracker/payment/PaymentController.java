package com.cmiethling.coffeetracker.tracker.payment;

import com.cmiethling.coffeetracker.api.PaymentsApi;
import com.cmiethling.coffeetracker.api.model.PaymentDto;
import com.cmiethling.coffeetracker.api.model.PaymentRequestDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
public class PaymentController implements PaymentsApi {

    @Override
    public ResponseEntity<List<PaymentDto>> listPayments(final Long personId) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @Override
    public ResponseEntity<PaymentDto> bookPayment(final Long personId, final PaymentRequestDto paymentRequestDto) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
