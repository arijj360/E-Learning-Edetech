package tn.esprit.spring.examcontentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Descripteur d'une grille : texte decrivant la performance attendue, eventuellement pour un critere. */
@Entity
@Table(name = "descriptor")
@Getter
@Setter
@NoArgsConstructor
public class Descriptor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2000)
    private String text;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "grid_id", nullable = false)
    private Grid grid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criterion_id")
    private Criterion criterion;
}
