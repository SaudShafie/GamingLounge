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
public class Membership {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(50) not null")
    @NotEmpty
    @Size(max = 50)
    private String membershipName;

    @Column(
            columnDefinition = "decimal(10,2) not null",
            check = @CheckConstraint(constraint = "price >= 0"))
    @NotNull
    @Digits(integer = 8, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal price;

    @Column(
            columnDefinition = "int ",
            check = @CheckConstraint(constraint = "duration_in_days > 0"))
    
    private Integer durationInDays;

    @Column(
            columnDefinition = "decimal(5,2) not null",
            check = @CheckConstraint(
                    constraint = "discount_percentage >= 0 and discount_percentage <= 100"))
    @NotNull
    @Digits(integer = 3, fraction = 2)
    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private BigDecimal discountPercentage;

    @Column(
            columnDefinition = "int not null",
            check = @CheckConstraint(constraint = "reward_points >= 0"))
    @NotNull
    @Min(0)
    private Integer rewardPoints;

    @Column(columnDefinition = "date ")
    private LocalDate startDate;

    @Column(columnDefinition = "date ")
    private LocalDate endDate;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;
}
