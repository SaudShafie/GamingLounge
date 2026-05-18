package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    Reservation findReservationById(Integer id);

    List<Reservation> findByReservationStatus(String reservationStatus);

    List<Reservation> findByUserIdAndReservationStatus(Integer userId, String reservationStatus);

    List<Reservation> findByUserId(Integer userId);

    long countByUserIdAndReservationStatus(Integer userId, String reservationStatus);

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.deviceId = :deviceId
              AND r.reservationStatus IN ('PENDING', 'ACTIVE')
              AND r.startTime < :endTime
              AND r.endTime > :startTime
              AND (:excludeId IS NULL OR r.id <> :excludeId)
            """)
    List<Reservation> findOverlappingDeviceReservations(
            @Param("deviceId") Integer deviceId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("excludeId") Integer excludeId);

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.roomId = :roomId
              AND r.reservationStatus IN ('PENDING', 'ACTIVE')
              AND r.startTime < :endTime
              AND r.endTime > :startTime
              AND (:excludeId IS NULL OR r.id <> :excludeId)
            """)
    List<Reservation> findOverlappingRoomReservations(
            @Param("roomId") Integer roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("excludeId") Integer excludeId);
}
