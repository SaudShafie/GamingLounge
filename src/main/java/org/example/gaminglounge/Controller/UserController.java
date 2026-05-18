package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping({"/register", "/add-user"})
    public ResponseEntity<?> register(@RequestBody @Valid User user, Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        userService.addUser(user);
        return ResponseEntity.status(200).body(new ApiResponse("User registered"));
    }

    @GetMapping("/staff/{staffUserId}/get-users")
    public ResponseEntity<?> listAll(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(userService.getUsers(staffUserId));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid User user,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        userService.updateUser(id, staffUserId, user);
        return ResponseEntity.status(200).body(new ApiResponse("User is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        userService.deleteUser(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("User is deleted"));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<?> balance(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(new ApiResponse(""+userService.getBalance(id)));
    }

    @GetMapping("/staff/{staffUserId}/desk-lookup/{customerUserId}")
    public ResponseEntity<?> deskLookup(
            @PathVariable Integer staffUserId, @PathVariable Integer customerUserId) {
        return ResponseEntity.status(200).body(userService.getCustomerDeskLookup(staffUserId, customerUserId));
    }
}
