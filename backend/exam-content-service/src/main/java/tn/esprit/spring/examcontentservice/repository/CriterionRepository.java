package tn.esprit.spring.examcontentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.spring.examcontentservice.entity.Criterion;

public interface CriterionRepository extends JpaRepository<Criterion, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
