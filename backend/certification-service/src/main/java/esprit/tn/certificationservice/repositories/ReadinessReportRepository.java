package esprit.tn.certificationservice.repositories;

import esprit.tn.certificationservice.entities.ReadinessReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReadinessReportRepository extends JpaRepository<ReadinessReport, Long> {
    List<ReadinessReport> findByUserKeycloakId(String userKeycloakId);
    List<ReadinessReport> findByCertificationId(Long certificationId);
}
