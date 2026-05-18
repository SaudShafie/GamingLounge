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
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "amount > 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @Positive
    private BigDecimal amount;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "payment_method IN ('CASH','BALANCE_CREDIT')"))
    @NotNull
    @Pattern(regexp = "^(CASH|BALANCE_CREDIT)$")
    private String paymentMethod;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "payment_status IN ('PAID','PENDING','FAILED')"))
    @NotNull
    @Pattern(regexp = "^(PAID|PENDING|FAILED)$")
    private String paymentStatus;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime transactionDate;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer reservationId;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;
}
