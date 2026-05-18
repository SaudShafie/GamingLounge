package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeviceRepository extends JpaRepository<Device, Integer> {

    Device findDeviceById(Integer id);

    List<Device> findByStatus(String status);

    List<Device> findByDeviceTypeIgnoreCase(String deviceType);


    long countByStatus(String status);
}
