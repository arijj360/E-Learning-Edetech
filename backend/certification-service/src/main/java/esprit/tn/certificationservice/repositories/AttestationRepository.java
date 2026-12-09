package esprit.tn.certificationservice.repositories;

import esprit.tn.certificationservice.entities.Attestation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AttestationRepository extends JpaRepository<Attestation, Long> {
    List<Attestation> findByUserKeycloakId(String userKeycloakId);
    List<Attestation> findByCertificationId(Long certificationId);
    Optional<Attestation> findByReference(String reference);
}
