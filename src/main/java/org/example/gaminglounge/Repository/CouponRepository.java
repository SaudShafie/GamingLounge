package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Integer> {

    Coupon findCouponById(Integer id);

    Coupon findByCouponCode(String couponCode);
}
