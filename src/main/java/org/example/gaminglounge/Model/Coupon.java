package org.example.gaminglounge.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(40) not null unique")
    @NotEmpty
    @Size(max = 40)
    private String couponCode;

    @Column(
            columnDefinition = "decimal(5,2) not null",
            check = @CheckConstraint(
                    constraint = "discount_percentage > 0 and discount_percentage <= 100"))
    @NotNull
    @Digits(integer = 3, fraction = 2)
    @DecimalMin("0.01")
    @DecimalMax("100.0")
    private BigDecimal discountPercentage;

    @Column(columnDefinition = "date not null")
    @NotNull
    private LocalDate expirationDate;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "minimum_purchase >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal minimumPurchase;

    // ISSUED = emailed; ACTIVE = valid; USED or EXPIRED = done.
    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "status IN ('ISSUED','ACTIVE','EXPIRED','USED')"))
    @NotNull
    @Pattern(regexp = "^(ISSUED|ACTIVE|EXPIRED|USED)$")
    private String status;

    @Column(columnDefinition = "int")
    private Integer userId;

    @Column(columnDefinition = "int")
    private Integer appliedReservationId;
}
