package org.example.gaminglounge.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(40) not null unique")
    @NotEmpty
    @Size(max = 40)
    private String invoiceNumber;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "subtotal >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal subtotal;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "tax >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal tax;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "total_amount >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal totalAmount;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime issuedAt;

    // When the final invoice email was sent.
    @Column(columnDefinition = "datetime")
    private LocalDateTime finalizedAt;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer reservationId;

    // Free snack line on the PDF (does not change what they paid).
    @Column(columnDefinition = "varchar(200)")
    @Size(max = 200)
    private String awardDescription;

    @Column(columnDefinition = "decimal(12,2) default 0")
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal awardValue;

    // Snack code for their next visit.
    @Column(columnDefinition = "varchar(40)")
    @Size(max = 40)
    private String awardCouponCode;

    @Column(columnDefinition = "date")
    private LocalDate awardCouponValidUntil;
}
