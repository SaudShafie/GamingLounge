package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Snack;
import org.example.gaminglounge.Service.SnackService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/snack")
@RequiredArgsConstructor
public class SnackController {

    private final SnackService snackService;

    @GetMapping("/get-snacks")
    public ResponseEntity<?> list() {
        return ResponseEntity.status(200).body(snackService.getSnacks());
    }

    @PostMapping("/staff/{staffUserId}/add-snack")
    public ResponseEntity<?> add(
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Snack snack,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        snackService.addSnack(staffUserId, snack);
        return ResponseEntity.status(200).body(new ApiResponse("New snack is added"));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Snack snack,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        snackService.updateSnack(id, staffUserId, snack);
        return ResponseEntity.status(200).body(new ApiResponse("Snack is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        snackService.deleteSnack(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Snack is deleted"));
    }
}
