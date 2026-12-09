package esprit.tn.certificationservice.repositories;

import esprit.tn.certificationservice.entities.Certification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CertificationRepository extends JpaRepository<Certification, Long> {
    Optional<Certification> findByCode(String code);
    boolean existsByCode(String code);
}
