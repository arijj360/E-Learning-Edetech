package tn.esprit.spring.examcontentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.spring.examcontentservice.entity.Descriptor;

import java.util.List;

public interface DescriptorRepository extends JpaRepository<Descriptor, Long> {

    List<Descriptor> findByGridIdOrderByIdAsc(Long gridId);

    List<Descriptor> findByCriterionId(Long criterionId);
}
