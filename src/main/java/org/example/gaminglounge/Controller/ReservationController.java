package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/reservation")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping("/active")
    public ResponseEntity<?> getActive() {
        return ResponseEntity.status(200).body(reservationService.getActiveReservations());
    }

    @GetMapping("/active/user/{userId}")
    public ResponseEntity<?> getActiveByUser(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(reservationService.getActiveReservationsByUser(userId));
    }

    @GetMapping("/staff/{staffUserId}/get-reservations")
    public ResponseEntity<?> listAll(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(reservationService.getReservations(staffUserId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(reservationService.findReservationById(id));
    }

    @GetMapping("/staff/{staffUserId}/desk-check/{reservationId}")
    public ResponseEntity<?> deskCheck(
            @PathVariable Integer staffUserId, @PathVariable Integer reservationId) {
        return ResponseEntity.status(200).body(reservationService.getDeskCheck(staffUserId, reservationId));
    }

    @PostMapping("/user/{userId}/device/{deviceId}")
    public ResponseEntity<?> createDeviceBooking(
            @PathVariable Integer userId,
            @PathVariable Integer deviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam String paymentMethod) {
        return ResponseEntity.status(200)
                .body(reservationService.createReservation(
                        userId, deviceId, null, startTime, endTime, paymentMethod));
    }

    @PostMapping("/user/{userId}/room/{roomId}")
    public ResponseEntity<?> createRoomBooking(
            @PathVariable Integer userId,
            @PathVariable Integer roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam String paymentMethod) {
        return ResponseEntity.status(200)
                .body(reservationService.createReservation(
                        userId, null, roomId, startTime, endTime, paymentMethod));
    }

    @PutMapping("/{id}/confirm-cash-payment/staff/{staffUserId}")
    public ResponseEntity<?> confirmCashPayment(
            @PathVariable Integer id, @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(reservationService.confirmCashPayment(id, staffUserId));
    }

    @PutMapping("/{id}/end/staff/{staffUserId}")
    public ResponseEntity<?> endSession(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(reservationService.endSession(id, staffUserId));
    }

    @PutMapping("/{id}/cancel/staff/{staffUserId}")
    public ResponseEntity<?> cancel(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(reservationService.cancelReservation(id, staffUserId));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        reservationService.deleteReservation(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Reservation is deleted"));
    }
}
