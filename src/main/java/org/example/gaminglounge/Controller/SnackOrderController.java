package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Service.SnackOrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/snack-order")
@RequiredArgsConstructor
public class SnackOrderController {

    private final SnackOrderService snackOrderService;

    @GetMapping("/by-reservation/{reservationId}")
    public ResponseEntity<?> getByReservation(@PathVariable Integer reservationId) {
        return ResponseEntity.status(200).body(snackOrderService.getByReservationId(reservationId));
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody Map<String, Object> request) {
        return ResponseEntity.status(200).body(snackOrderService.createSnackOrder(request));
    }

    @PostMapping("/for-reservation/{reservationId}")
    public ResponseEntity<?> createForReservation(
            @PathVariable Integer reservationId, @RequestBody Map<String, Object> request) {
        return ResponseEntity.status(200).body(snackOrderService.createForReservation(reservationId, request));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        snackOrderService.deleteSnackOrder(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Snack order is deleted"));
    }
}
