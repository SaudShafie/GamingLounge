package org.example.gaminglounge.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
@Table(name = "employee")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(
            columnDefinition = "varchar(50) not null unique",
            check = @CheckConstraint(constraint = "char_length(username) >= 4"))
    @NotEmpty
    @Size(min = 4, max = 50)
    @Pattern(regexp = "^[a-zA-Z0-9_]+$")
    private String username;

    @JsonIgnore
    @Column(columnDefinition = "varchar(100) not null")
    @NotEmpty
    @Size(min = 6, max = 100)
    private String password;

    @Column(columnDefinition = "varchar(100) not null")
    @NotEmpty
    @Size(max = 100)
    private String fullName;

    @Column(columnDefinition = "varchar(100) not null unique")
    @Email
    @NotEmpty
    @Size(max = 100)
    private String email;

    @Column(columnDefinition = "varchar(20) not null")
    @NotEmpty
    @Pattern(regexp = "^\\+?[0-9]{8,15}$")
    private String phoneNumber;

    @Column(
            columnDefinition = "decimal(12,2) not null",
            check = @CheckConstraint(constraint = "salary > 0"))
    @NotNull
    @Digits(integer = 8, fraction = 2)
    @Positive
    private BigDecimal salary;

    @Column(
            columnDefinition = "varchar(20) not null default 'ACTIVE'",
            check = @CheckConstraint(constraint = "status IN ('ACTIVE','TERMINATED')"))
    private String status;

    @Column(columnDefinition = "time not null")
    @NotNull
    private LocalTime shiftStart;

    @Column(columnDefinition = "time not null")
    @NotNull
    private LocalTime shiftEnd;

    @Column(columnDefinition = "date not null")
    @NotNull
    private LocalDate hireDate;
}
