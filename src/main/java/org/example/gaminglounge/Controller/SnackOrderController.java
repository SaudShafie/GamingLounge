package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Service.SnackOrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/snack-order")
@RequiredArgsConstructor
public class SnackOrderController {

    private final SnackOrderService snackOrderService;

    @GetMapping("/by-reservation/{reservationId}")
    public ResponseEntity<?> getByReservation(@PathVariable Integer reservationId) {
        return ResponseEntity.status(200).body(snackOrderService.getByReservationId(reservationId));
    }

    @PostMapping("/user/{userId}/snack/{snackId}/quantity/{quantity}")
    public ResponseEntity<?> createWalkIn(
            @PathVariable Integer userId,
            @PathVariable Integer snackId,
            @PathVariable Integer quantity) {
        return ResponseEntity.status(200)
                .body(snackOrderService.createSnackOrder(userId, snackId, quantity, null));
    }

    @PostMapping("/reservation/{reservationId}/snack/{snackId}/quantity/{quantity}")
    public ResponseEntity<?> createForReservation(
            @PathVariable Integer reservationId,
            @PathVariable Integer snackId,
            @PathVariable Integer quantity) {
        return ResponseEntity.status(200)
                .body(snackOrderService.createForReservation(reservationId, snackId, quantity));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        snackOrderService.deleteSnackOrder(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Snack order is deleted"));
    }
}
