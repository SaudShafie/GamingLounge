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
public class SnackOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(
            columnDefinition = "int not null",
            check = @CheckConstraint(constraint = "quantity > 0"))
    @NotNull
    @Positive
    private Integer quantity;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "total_price >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal totalPrice;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime orderedAt;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer snackId;

    @Column(columnDefinition = "int")
    private Integer reservationId;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;
}
