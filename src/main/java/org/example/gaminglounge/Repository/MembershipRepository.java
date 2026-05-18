package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface MembershipRepository extends JpaRepository<Membership, Integer> {

    Membership findMembershipById(Integer id);

    List<Membership> findByUserId(Integer userId);

    @Query("""
            SELECT m FROM Membership m
            WHERE m.userId = :userId
              AND m.startDate <= :today
              AND m.endDate >= :today
            ORDER BY m.discountPercentage DESC
            """)
    List<Membership> findActiveByUserId(@Param("userId") Integer userId, @Param("today") LocalDate today);
}
