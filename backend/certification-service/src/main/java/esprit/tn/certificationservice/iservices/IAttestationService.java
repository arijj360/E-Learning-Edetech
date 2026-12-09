package esprit.tn.certificationservice.iservices;

import esprit.tn.certificationservice.entities.Attestation;
import java.util.List;

public interface IAttestationService {
    Attestation create(Long certificationId, Attestation attestation);
    List<Attestation> getAll();
    Attestation getById(Long id);
    Attestation getByReference(String reference);
    List<Attestation> getByUser(String userKeycloakId);
    List<Attestation> getByCertification(Long certificationId);
    Attestation update(Long id, Attestation attestation);
    void delete(Long id);
}
