package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employee")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping("/staff/{staffUserId}/get-employees")
    public ResponseEntity<?> list(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(employeeService.getEmployees(staffUserId));
    }

    @GetMapping("/staff/{staffUserId}/on-shift")
    public ResponseEntity<?> onShift(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(employeeService.getEmployeesOnShift(staffUserId));
    }

    @GetMapping("/staff/{staffUserId}/verify-session")
    public ResponseEntity<?> verifySession(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(employeeService.verifyStaffSession(staffUserId));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<?> byUser(@PathVariable Integer userId) {
        return ResponseEntity.status(200).body(employeeService.findByUserId(userId));
    }

    @PostMapping("/staff/{staffUserId}/add-employee/{username}/{password}")
    public ResponseEntity<?> hire(
            @PathVariable Integer staffUserId,
            @PathVariable String username,
            @PathVariable String password,
            @RequestBody @Valid Employee employee,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        return ResponseEntity.status(200).body(employeeService.hireEmployee(staffUserId, employee, username, password));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Employee employee,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        employeeService.updateEmployee(id, staffUserId, employee);
        return ResponseEntity.status(200).body(new ApiResponse("Employee is updated"));
    }

    @PutMapping("/{id}/staff/{staffUserId}/terminate")
    public ResponseEntity<?> terminate(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        employeeService.terminateEmployee(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Employee terminated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        employeeService.deleteEmployee(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Employee terminated"));
    }
}
