package com.cmiethling.coffeetracker.tracker.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // id as tie-breaker for payments with the same timestamp
    List<Payment> findAllByPersonIdOrderByPaidAtDescIdDesc(long personId);

    // coalesce: sum over no rows is null
    @Query("select coalesce(sum(p.amountCents), 0L) from Payment p where p.personId = :personId")
    long sumAmountCentsByPersonId(long personId);
}
