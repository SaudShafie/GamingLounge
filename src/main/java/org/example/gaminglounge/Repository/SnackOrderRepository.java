package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.SnackOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SnackOrderRepository extends JpaRepository<SnackOrder, Integer> {

    SnackOrder findSnackOrderById(Integer id);

    List<SnackOrder> findByReservationId(Integer reservationId);

    List<SnackOrder> findByUserId(Integer userId);
}
