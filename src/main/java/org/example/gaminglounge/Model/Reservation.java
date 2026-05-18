package org.example.gaminglounge.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime startTime;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime endTime;

    @Column(
            columnDefinition = "decimal(10,2) not null",
            check = @CheckConstraint(constraint = "total_hours > 0"))
    @NotNull
    @Digits(integer = 8, fraction = 2)
    @Positive
    private BigDecimal totalHours;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "subtotal_price >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal subtotalPrice;

    @Column(
            columnDefinition = "decimal(5,2) not null default 0",
            check = @CheckConstraint(
                    constraint = "membership_discount_percent >= 0 and membership_discount_percent <= 100"))
    @NotNull
    @Digits(integer = 3, fraction = 2)
    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private BigDecimal membershipDiscountPercent;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "total_price >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal totalPrice;

    @Column(columnDefinition = "int")
    private Integer membershipId;

    // Coupon applied during an active session (before end).
    @Column(columnDefinition = "int")
    private Integer appliedCouponId;

    @Column(
            columnDefinition = "decimal(5,2) not null default 0",
            check = @CheckConstraint(
                    constraint = "coupon_discount_percent >= 0 and coupon_discount_percent <= 100"))
    @NotNull
    @Digits(integer = 3, fraction = 2)
    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private BigDecimal couponDiscountPercent;

    @Column(
            columnDefinition = "decimal(12,2) not null default 0",
            check = @CheckConstraint(constraint = "coupon_discount_amount >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal couponDiscountAmount;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "reservation_status IN ('PENDING','ACTIVE','FINISHED','CANCELLED')"))
    @NotNull
    @Pattern(regexp = "^(PENDING|ACTIVE|FINISHED|CANCELLED)$")
    private String reservationStatus;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "payment_method IN ('CASH','BALANCE_CREDIT')"))
    @NotNull
    @Pattern(regexp = "^(CASH|BALANCE_CREDIT)$")
    private String paymentMethod;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime createdAt;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;

    @Column(columnDefinition = "int")
    private Integer deviceId;

    @Column(columnDefinition = "int")
    private Integer roomId;

    // Staff who confirmed cash payment.
    @Column(columnDefinition = "int")
    private Integer cashConfirmedByEmployeeId;

    // Staff who ended the session.
    @Column(columnDefinition = "int")
    private Integer endedByEmployeeId;

    // Staff who cancelled the booking.
    @Column(columnDefinition = "int")
    private Integer cancelledByEmployeeId;
}
