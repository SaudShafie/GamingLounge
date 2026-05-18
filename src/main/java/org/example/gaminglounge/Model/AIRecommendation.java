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
public class AIRecommendation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(columnDefinition = "varchar(120) not null")
    @NotEmpty
    @Size(max = 120)
    private String recommendedSnack;

    @Column(columnDefinition = "bit not null")
    @NotNull
    private Boolean rewardEligible;

    @Column(columnDefinition = "varchar(500) not null")
    @NotEmpty
    @Size(max = 500)
    private String recommendationReason;

    @Column(columnDefinition = "datetime not null")
    @NotNull
    private LocalDateTime generatedAt;

    @Column(columnDefinition = "int not null")
    @NotNull
    private Integer userId;
}
