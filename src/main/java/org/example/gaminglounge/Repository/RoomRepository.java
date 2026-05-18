package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Integer> {

    Room findRoomById(Integer id);

    List<Room> findByStatus(String status);

    List<Room> findByRoomTypeIgnoreCase(String roomType);

    long countByStatus(String status);
}
