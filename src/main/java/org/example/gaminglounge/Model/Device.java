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
public class Device {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(80) not null")
    @NotEmpty
    @Size(max = 80)
    private String deviceName;

    @Column(columnDefinition = "varchar(50) not null")
    @NotEmpty
    @Size(max = 50)
    private String deviceType;

    @Column(columnDefinition = "text not null")
    @NotEmpty
    private String specs;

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
                    constraint = "status IN ('AVAILABLE','RESERVED','IN_USE','MAINTENANCE')"))
    @NotNull
    @Pattern(regexp = "^(AVAILABLE|RESERVED|IN_USE|MAINTENANCE)$")
    private String status;
}
