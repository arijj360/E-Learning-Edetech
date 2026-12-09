package esprit.tn.certificationservice.repositories;

import esprit.tn.certificationservice.entities.CertificationLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CertificationLevelRepository extends JpaRepository<CertificationLevel, Long> {
    List<CertificationLevel> findByCertificationId(Long certificationId);
}
