package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Device;
import org.example.gaminglounge.Service.DeviceService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping("/get-devices")
    public ResponseEntity<?> list() {
        return ResponseEntity.status(200).body(deviceService.getDevices());
    }

    @PostMapping("/staff/{staffUserId}/add-device")
    public ResponseEntity<?> add(
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Device device,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        deviceService.addDevice(staffUserId, device);
        return ResponseEntity.status(200).body(new ApiResponse("New device is added"));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Device device,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        deviceService.updateDevice(id, staffUserId, device);
        return ResponseEntity.status(200).body(new ApiResponse("Device is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        deviceService.deleteDevice(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Device is deleted"));
    }

    @GetMapping("/availability")
    public ResponseEntity<?> listDeviceAvailability() {
        return ResponseEntity.status(200).body(deviceService.listAllAvailability());
    }

    @GetMapping("/availability/summary")
    public ResponseEntity<?> deviceAvailabilitySummary() {
        return ResponseEntity.status(200).body(deviceService.getAvailabilitySummary());
    }

    @GetMapping("/availability/by-status/{status}")
    public ResponseEntity<?> devicesByStatus(@PathVariable String status) {
        return ResponseEntity.status(200).body(deviceService.listByAvailabilityStatus(status));
    }

    @GetMapping("/availability/by-type/{type}")
    public ResponseEntity<?> devicesByType(@PathVariable String type) {
        return ResponseEntity.status(200).body(deviceService.listByDeviceType(type));
    }

    @GetMapping("/availability/by-id/{id}")
    public ResponseEntity<?> deviceAvailabilityById(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(deviceService.getAvailabilityById(id));
    }

    @PutMapping("/availability/{id}/status/{status}/staff/{staffUserId}")
    public ResponseEntity<?> updateDeviceStatus(
            @PathVariable Integer id,
            @PathVariable String status,
            @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(deviceService.updateAvailabilityStatus(id, status, staffUserId));
    }
}
