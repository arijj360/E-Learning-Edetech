package tn.esprit.spring.examcontentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Grille d'evaluation pour un niveau et une langue.
 * Elle regroupe des criteres (agregation) et possede ses descripteurs (composition).
 */
@Entity
@Table(name = "grid")
@Getter
@Setter
@NoArgsConstructor
public class Grid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CEFRLevel level;

    @Column(nullable = false)
    private String language;

    @ManyToMany
    @JoinTable(name = "grid_criterion",
            joinColumns = @JoinColumn(name = "grid_id"),
            inverseJoinColumns = @JoinColumn(name = "criterion_id"))
    @OrderBy("id ASC")
    private Set<Criterion> criteria = new LinkedHashSet<>();

    @OneToMany(mappedBy = "grid", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Descriptor> descriptors = new ArrayList<>();
}
