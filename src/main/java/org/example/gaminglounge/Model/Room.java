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
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(80) not null")
    @NotEmpty
    @Size(max = 80)
    private String roomName;

    @Column(columnDefinition = "varchar(50) not null")
    @NotEmpty
    @Size(max = 50)
    private String roomType;

    @Column(
            columnDefinition = "int not null",
            check = @CheckConstraint(constraint = "capacity > 0"))
    @NotNull
    @Positive
    private Integer capacity;

    @Column(
            columnDefinition = "decimal(10,2) not null",
            check = @CheckConstraint(constraint = "hourly_price >= 0"))
    @NotNull
    @Digits(integer = 8, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal hourlyPrice;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "status IN ('AVAILABLE','RESERVED','OCCUPIED')"))
    @NotNull
    @Pattern(regexp = "^(AVAILABLE|RESERVED|OCCUPIED)$")
    private String status;
}
