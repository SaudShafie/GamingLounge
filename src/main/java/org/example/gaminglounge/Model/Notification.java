package org.example.gaminglounge.Model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Entity
@NoArgsConstructor
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(120) not null")
    @NotEmpty
    @Size(max = 120)
    private String title;

    @Column(columnDefinition = "varchar(500) not null")
    @NotEmpty
    @Size(max = 500)
    private String message;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "notification_type IN ('EMAIL','WHATSAPP')"))
    @NotNull
    @Pattern(regexp = "^(EMAIL|WHATSAPP)$")
    private String notificationType;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime sentAt;

    @Column(
            columnDefinition = "varchar(20) not null",
            check = @CheckConstraint(
                    constraint = "status IN ('SENT','FAILED','PENDING')"))
    @NotNull
    @Pattern(regexp = "^(SENT|FAILED|PENDING)$")
    private String status;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;
}
