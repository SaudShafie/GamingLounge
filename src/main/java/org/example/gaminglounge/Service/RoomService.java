package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Room;
import org.example.gaminglounge.Repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoomService {

    private static final Set<String> ROOM_STATUSES = Set.of("AVAILABLE", "RESERVED", "OCCUPIED");
    private static final Set<String> ROOM_TYPES = Set.of("PC", "PS5", "XBOX", "NINTENDO", "VR", "MULTI");

    private final RoomRepository roomRepository;
    private final UserService userService;

    public List<Room> getRooms() {
        List<Room> rooms = roomRepository.findAll();
        if (rooms.isEmpty()) {
            throw new ApiException("Rooms not found");
        }
        return rooms;
    }

    public void addRoom(Integer staffUserId, Room room) {
        userService.requireEmployeeOrAdmin(staffUserId);
        normalizeRoomType(room);
        roomRepository.save(room);
    }

    public void deleteRoom(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Room room = roomRepository.findRoomById(id);
        if (room == null) {
            throw new ApiException("Room not found");
        }
        roomRepository.delete(room);
    }

    public void updateRoom(Integer id, Integer staffUserId, Room room) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Room existing = roomRepository.findRoomById(id);
        if (existing == null) {
            throw new ApiException("Room not found");
        }
        normalizeRoomType(room);
        existing.setRoomName(room.getRoomName());
        existing.setRoomType(room.getRoomType());
        existing.setCapacity(room.getCapacity());
        existing.setHourlyPrice(room.getHourlyPrice());
        existing.setStatus(room.getStatus());
        roomRepository.save(existing);
    }

    public Room findRoomById(Integer id) {
        Room room = roomRepository.findRoomById(id);
        if (room == null) {
            throw new ApiException("Room not found");
        }
        return room;
    }

    public List<Room> listAllAvailability() {
        return roomRepository.findAll();
    }

    public Map<String, Integer> getAvailabilitySummary() {
        Map<String, Integer> summary = new LinkedHashMap<>();
        summary.put("total", (int) roomRepository.count());
        summary.put("available", (int) roomRepository.countByStatus("AVAILABLE"));
        summary.put("reserved", (int) roomRepository.countByStatus("RESERVED"));
        summary.put("occupied", (int) roomRepository.countByStatus("OCCUPIED"));
        return summary;
    }

    public List<Room> listByAvailabilityStatus(String status) {
        validateRoomStatus(status);
        return roomRepository.findByStatus(status.toUpperCase());
    }

    public List<Room> listByRoomType(String roomType) {
        return roomRepository.findByRoomTypeIgnoreCase(normalizeRoomTypeValue(roomType));
    }

    public String formatBookingLabel(Room room) {
        return room.getRoomName() + " (" + room.getRoomType() + ")";
    }

    public Room getAvailabilityById(Integer id) {
        return findRoomById(id);
    }

    public Room setAvailabilityStatus(Integer id, String status) {
        validateRoomStatus(status);
        Room room = findRoomById(id);
        room.setStatus(status.toUpperCase());
        return roomRepository.save(room);
    }

    public Room updateAvailabilityStatus(Integer id, String status, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        return setAvailabilityStatus(id, status);
    }

    private static void normalizeRoomType(Room room) {
        room.setRoomType(normalizeRoomTypeValue(room.getRoomType()));
    }

    private static String normalizeRoomTypeValue(String roomType) {
        if (roomType == null || roomType.isBlank()) {
            throw new ApiException("roomType is required (e.g. PC, PS5, XBOX).");
        }
        String normalized = roomType.trim().toUpperCase();
        if (!ROOM_TYPES.contains(normalized)) {
            throw new ApiException("Invalid roomType. Use: " + String.join(", ", ROOM_TYPES));
        }
        return normalized;
    }

    private static void validateRoomStatus(String status) {
        if (status == null || !ROOM_STATUSES.contains(status.toUpperCase())) {
            throw new ApiException("Invalid room status. Use: AVAILABLE, RESERVED, or OCCUPIED.");
        }
    }
}
