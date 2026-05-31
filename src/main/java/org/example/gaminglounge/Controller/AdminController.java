package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Admin;
import org.example.gaminglounge.Service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/staff/{staffUserId}/get-admins")
    public ResponseEntity<?> list(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(adminService.getAdmins(staffUserId));
    }

    @GetMapping("/staff/{staffUserId}/verify-session")
    public ResponseEntity<?> verifySession(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(adminService.verifyAdminSession(staffUserId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(adminService.findAdminById(id));
    }

    @PostMapping({
        "/add-admin/{username}/{password}",
        "/staff/{staffUserId}/add-admin/{username}/{password}"
    })
    public ResponseEntity<?> create(
            @PathVariable(required = false) Integer staffUserId,
            @PathVariable String username,
            @PathVariable String password,
            @RequestBody @Valid Admin admin) {
        return ResponseEntity.status(200)
                .body(adminService.createAdmin(staffUserId, admin, username, password));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Admin admin) {
        adminService.updateAdmin(id, staffUserId, admin);
        return ResponseEntity.status(200).body(new ApiResponse("Admin is updated"));
    }

    @PutMapping("/{id}/staff/{staffUserId}/terminate")
    public ResponseEntity<?> terminate(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        adminService.terminateAdmin(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Admin terminated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        adminService.deleteAdmin(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Admin terminated"));
    }
}
