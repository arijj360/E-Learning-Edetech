package tn.esprit.spring.examcontentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Critere d'evaluation, reference par simulation-service via son criterionId. */
@Entity
@Table(name = "criterion")
@Getter
@Setter
@NoArgsConstructor
public class Criterion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 1000)
    private String description;
}
