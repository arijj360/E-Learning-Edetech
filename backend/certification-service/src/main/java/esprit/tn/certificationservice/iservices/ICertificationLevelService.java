package esprit.tn.certificationservice.iservices;

import esprit.tn.certificationservice.entities.CertificationLevel;
import java.util.List;

public interface ICertificationLevelService {
    CertificationLevel create(Long certificationId, CertificationLevel level);
    List<CertificationLevel> getByCertification(Long certificationId);
    CertificationLevel getById(Long id);
    CertificationLevel update(Long id, CertificationLevel level);
    void delete(Long id);
}
