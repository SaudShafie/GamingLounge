package org.example.gaminglounge.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
public class Snack {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(80) not null")
    @NotEmpty
    @Size(max = 80)
    private String snackName;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "category IN ('DRINKS','CHIPS','CANDY','MEALS')"))
    @NotNull
    @Pattern(regexp = "^(DRINKS|CHIPS|CANDY|MEALS)$")
    private String category;

    @Column(
            columnDefinition = "decimal(10,2) not null",
            check = @CheckConstraint(constraint = "price >= 0"))
    @NotNull
    @Digits(integer = 8, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal price;

    @Column(
            columnDefinition = "int not null",
            check = @CheckConstraint(constraint = "quantity >= 0"))
    @NotNull
    @Min(0)
    private Integer quantity;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "availability_status IN ('AVAILABLE','OUT_OF_STOCK')"))
    @NotNull
    @Pattern(regexp = "^(AVAILABLE|OUT_OF_STOCK)$")
    private String availabilityStatus;
}
