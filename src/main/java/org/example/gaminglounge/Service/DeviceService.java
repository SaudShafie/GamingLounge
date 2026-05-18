package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Device;
import org.example.gaminglounge.Repository.DeviceRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final UserService userService;

    public List<Device> getDevices() {
        List<Device> devices = deviceRepository.findAll();
        if (devices.isEmpty()) {
            throw new ApiException("Devices not found");
        }
        return devices;
    }

    public void addDevice(Integer staffUserId, Device device) {
        userService.requireEmployeeOrAdmin(staffUserId);
        deviceRepository.save(device);
    }

    public void deleteDevice(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Device device = deviceRepository.findDeviceById(id);
        if (device == null) {
            throw new ApiException("Device not found");
        }
        deviceRepository.delete(device);
    }

    public void updateDevice(Integer id, Integer staffUserId, Device device) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Device existing = deviceRepository.findDeviceById(id);
        if (existing == null) {
            throw new ApiException("Device not found");
        }
        existing.setDeviceName(device.getDeviceName());
        existing.setDeviceType(device.getDeviceType());
        existing.setSpecs(device.getSpecs());
        existing.setHourlyPrice(device.getHourlyPrice());
        existing.setStatus(device.getStatus());
        deviceRepository.save(existing);
    }

    public Device findDeviceById(Integer id) {
        Device device = deviceRepository.findDeviceById(id);
        if (device == null) {
            throw new ApiException("Device not found");
        }
        return device;
    }

    public List<Device> listAllAvailability() {
        return deviceRepository.findAll();
    }

    public Map<String, Integer> getAvailabilitySummary() {
        Map<String, Integer> summary = new LinkedHashMap<>();
        summary.put("total", (int) deviceRepository.count());
        summary.put("available", (int) deviceRepository.countByStatus("AVAILABLE"));
        summary.put("reserved", (int) deviceRepository.countByStatus("RESERVED"));
        summary.put("inUse", (int) deviceRepository.countByStatus("IN_USE"));
        summary.put("maintenance", (int) deviceRepository.countByStatus("MAINTENANCE"));
        return summary;
    }

    public List<Device> listByAvailabilityStatus(String status) {
        validateDeviceStatus(status);
        return deviceRepository.findByStatus(status.toUpperCase());
    }

    public List<Device> listByDeviceType(String deviceType) {
        return deviceRepository.findByDeviceTypeIgnoreCase(deviceType);
    }

    public Device getAvailabilityById(Integer id) {
        return findDeviceById(id);
    }

    // Room/device status when a booking starts or ends.
    public Device setAvailabilityStatus(Integer id, String status) {
        validateDeviceStatus(status);
        Device device = findDeviceById(id);
        device.setStatus(status.toUpperCase());
        return deviceRepository.save(device);
    }

    public Device updateAvailabilityStatus(Integer id, String status, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        return setAvailabilityStatus(id, status);
    }

    private static void validateDeviceStatus(String status) {
        if (status == null || !Set.of("AVAILABLE", "RESERVED", "IN_USE", "MAINTENANCE").contains(status.toUpperCase())) {
            throw new ApiException("Invalid device status. Use: AVAILABLE, RESERVED, IN_USE, or MAINTENANCE.");
        }
    }
}
