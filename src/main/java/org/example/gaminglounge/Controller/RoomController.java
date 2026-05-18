package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Room;
import org.example.gaminglounge.Service.RoomService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/room")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping("/get-rooms")
    public ResponseEntity<?> list() {
        return ResponseEntity.status(200).body(roomService.getRooms());
    }

    @PostMapping("/staff/{staffUserId}/add-room")
    public ResponseEntity<?> add(
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Room room,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        roomService.addRoom(staffUserId, room);
        return ResponseEntity.status(200).body(new ApiResponse("New room is added"));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Room room,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        roomService.updateRoom(id, staffUserId, room);
        return ResponseEntity.status(200).body(new ApiResponse("Room is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        roomService.deleteRoom(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Room is deleted"));
    }

    @GetMapping("/availability")
    public ResponseEntity<?> listRoomAvailability() {
        return ResponseEntity.status(200).body(roomService.listAllAvailability());
    }

    @GetMapping("/availability/summary")
    public ResponseEntity<?> roomAvailabilitySummary() {
        return ResponseEntity.status(200).body(roomService.getAvailabilitySummary());
    }

    @GetMapping("/availability/by-status/{status}")
    public ResponseEntity<?> roomsByStatus(@PathVariable String status) {
        return ResponseEntity.status(200).body(roomService.listByAvailabilityStatus(status));
    }

    @GetMapping("/availability/by-type/{type}")
    public ResponseEntity<?> roomsByType(@PathVariable String type) {
        return ResponseEntity.status(200).body(roomService.listByRoomType(type));
    }

    @GetMapping("/availability/by-id/{id}")
    public ResponseEntity<?> roomAvailabilityById(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(roomService.getAvailabilityById(id));
    }

    @PutMapping("/availability/{id}/status/{status}/staff/{staffUserId}")
    public ResponseEntity<?> updateRoomStatus(
            @PathVariable Integer id,
            @PathVariable String status,
            @PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(roomService.updateAvailabilityStatus(id, status, staffUserId));
    }
}
