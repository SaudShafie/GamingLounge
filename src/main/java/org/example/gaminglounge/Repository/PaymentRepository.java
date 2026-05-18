package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    Payment findPaymentById(Integer id);

    Payment findByReservationId(Integer reservationId);

    List<Payment> findByUserId(Integer userId);
}
