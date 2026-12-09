package esprit.tn.certificationservice.iservices;

import esprit.tn.certificationservice.entities.ReadinessReport;
import java.util.List;

public interface IReadinessReportService {
    ReadinessReport create(Long certificationId, ReadinessReport report);
    List<ReadinessReport> getAll();
    ReadinessReport getById(Long id);
    List<ReadinessReport> getByUser(String userKeycloakId);
    ReadinessReport update(Long id, ReadinessReport report);
    void delete(Long id);
}
