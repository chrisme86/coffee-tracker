package com.cmiethling.coffeetracker.tracker.payment;

import com.cmiethling.coffeetracker.api.PaymentsApi;
import com.cmiethling.coffeetracker.api.model.PaymentDto;
import com.cmiethling.coffeetracker.api.model.PaymentRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// mapping and validation annotations are inherited from the generated interface
@RestController
@RequiredArgsConstructor
public class PaymentController implements PaymentsApi {

    private final PaymentService paymentService;

    @Override
    public ResponseEntity<List<PaymentDto>> listPayments(final Long personId) {
        return ResponseEntity.ok(this.paymentService.list(personId));
    }

    // 201 without Location: a single payment has no URL of its own
    @Override
    public ResponseEntity<PaymentDto> bookPayment(final Long personId, final PaymentRequestDto paymentRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.paymentService.book(personId, paymentRequestDto.getAmountCents()));
    }
}
