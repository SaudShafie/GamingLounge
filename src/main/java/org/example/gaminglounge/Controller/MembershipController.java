package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Membership;
import org.example.gaminglounge.Service.MembershipService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/membership")
@RequiredArgsConstructor
public class MembershipController {

    private final MembershipService membershipService;

    @GetMapping("/active/user/{userId}")
    public ResponseEntity<?> getActiveForUser(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(membershipService.listActiveMembershipsForUser(userId));
    }

    @GetMapping("/staff/{staffUserId}/get-memberships")
    public ResponseEntity<?> list(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(membershipService.getMemberships(staffUserId));
    }

    @PostMapping("/staff/{staffUserId}/add-membership")
    public ResponseEntity<?> add(
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Membership membership,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        membershipService.addMembership(staffUserId, membership);
        return ResponseEntity.status(200).body(new ApiResponse("New membership is added"));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Membership membership,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        membershipService.updateMembership(id, staffUserId, membership);
        return ResponseEntity.status(200).body(new ApiResponse("Membership is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        membershipService.deleteMembership(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Membership is deleted"));
    }
}
