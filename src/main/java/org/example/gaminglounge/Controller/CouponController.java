package org.example.gaminglounge.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Api.ApiResponse;
import org.example.gaminglounge.Model.Coupon;
import org.example.gaminglounge.Service.CouponService;
import org.example.gaminglounge.Service.ReservationService;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.*;

// Staff coupons: create, email, then redeem at the desk.
@RestController
@RequestMapping("/api/v1/coupon")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;
    private final ReservationService reservationService;

    @GetMapping("/staff/{staffUserId}/get-coupons")
    public ResponseEntity<?> list(@PathVariable Integer staffUserId) {
        return ResponseEntity.status(200).body(couponService.getCoupons(staffUserId));
    }

    @GetMapping("/staff/{staffUserId}/lookup/{couponCode}")
    public ResponseEntity<?> lookup(@PathVariable Integer staffUserId, @PathVariable String couponCode) {
        return ResponseEntity.status(200).body(couponService.lookupByCode(couponCode));
    }

    @PostMapping({
        "/staff/{staffUserId}/add-coupon",
        "/staff/{staffUserId}/add-coupon/message/{message}"
    })
    public ResponseEntity<?> add(
            @PathVariable Integer staffUserId,
            @PathVariable(required = false) String message,
            @RequestBody @Valid Coupon coupon,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        return ResponseEntity.status(200).body(couponService.createCouponForUser(staffUserId, coupon, message));
    }

    @PutMapping("/staff/{staffUserId}/redeem/{couponCode}/reservation/{reservationId}")
    public ResponseEntity<?> redeemOnReservation(
            @PathVariable Integer staffUserId,
            @PathVariable String couponCode,
            @PathVariable Integer reservationId) {
        if (!StringUtils.hasText(couponCode)) {
            throw new ApiException("couponCode is required.");
        }
        return ResponseEntity.status(200)
                .body(reservationService.applyCouponToActiveSession(reservationId, staffUserId, couponCode));
    }

    @PutMapping("/staff/{staffUserId}/redeem-snack/{couponCode}")
    public ResponseEntity<?> redeemSnack(
            @PathVariable Integer staffUserId, @PathVariable String couponCode) {
        if (!StringUtils.hasText(couponCode)) {
            throw new ApiException("couponCode is required.");
        }
        return ResponseEntity.status(200).body(couponService.redeemSnackVoucher(staffUserId, couponCode));
    }

    @PutMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @PathVariable Integer staffUserId,
            @RequestBody @Valid Coupon coupon,
            Errors errors) {
        if (errors.hasErrors()) {
            return ResponseEntity.status(400).body(new ApiResponse(errors.getFieldError().getDefaultMessage()));
        }
        couponService.updateCoupon(id, staffUserId, coupon);
        return ResponseEntity.status(200).body(new ApiResponse("Coupon is updated"));
    }

    @DeleteMapping("/{id}/staff/{staffUserId}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @PathVariable Integer staffUserId) {
        couponService.deleteCoupon(id, staffUserId);
        return ResponseEntity.status(200).body(new ApiResponse("Coupon is deleted"));
    }
}
