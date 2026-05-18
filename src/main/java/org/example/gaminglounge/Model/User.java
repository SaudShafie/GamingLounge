package org.example.gaminglounge.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
@Table(name = "users")
public class User {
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

    @Column(columnDefinition = "varchar(100) not null unique")
    @Email
    @NotEmpty
    @Size(max = 100)
    private String email;

    @Column(columnDefinition = "varchar(20) not null")
    @NotEmpty
    @Pattern(regexp = "^\\+?[0-9]{8,15}$")
    private String phoneNumber;

    @Column(columnDefinition = "varchar(100) not null")
    @NotEmpty
    @Size(min = 6, max = 100)
    private String password;

    @Column(
            columnDefinition = "decimal(12,2) not null default 0",
            check = @CheckConstraint(constraint = "total_spent >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    private BigDecimal totalSpent;

    @Column(
            columnDefinition = "decimal(12,2) not null default 0",
            check = @CheckConstraint(constraint = "balance >= 0"))
    @NotNull
    @Digits(integer = 10, fraction = 2)
    @DecimalMin("0.0")
    private BigDecimal balance;

    // Hidden visit score for rewards (not sent to customers).
    @JsonIgnore
    @Column(
            columnDefinition = "int default 0",
            check = @CheckConstraint(constraint = "loyalty_points >= 0"))

    @Min(0)
    private Integer loyaltyPoints;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "role IN ('CUSTOMER','EMPLOYEE','ADMIN')"))
    @NotNull
    @Pattern(regexp = "^(CUSTOMER|EMPLOYEE|ADMIN)$")
    private String role;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime createdAt;
}
