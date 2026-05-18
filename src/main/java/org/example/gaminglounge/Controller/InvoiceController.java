package org.example.gaminglounge.Controller;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Service.InvoiceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Invoices are built from reservations; PDF goes out when the session ends.
@RestController
@RequestMapping("/api/v1/invoice")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping("/staff/{staffUserId}/get-invoices")
    public ResponseEntity<?> listAll(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(invoiceService.getInvoices(staffUserId));
    }

    @GetMapping("/by-reservation/{reservationId}")
    public ResponseEntity<?> getByReservation(@PathVariable Integer reservationId) {
        return ResponseEntity.status(200).body(invoiceService.findByReservationId(reservationId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(invoiceService.findInvoiceById(id));
    }
}
