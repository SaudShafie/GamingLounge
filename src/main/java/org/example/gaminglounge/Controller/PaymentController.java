package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Payments are created only when a reservation is booked.
@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<?> getByUser(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(paymentService.getPaymentsByUser(userId));
    }

    @GetMapping("/by-reservation/{reservationId}")
    public ResponseEntity<?> getByReservation(@PathVariable Integer reservationId) {
        return ResponseEntity.status(200).body(paymentService.findPaymentByReservationId(reservationId));
    }
}
