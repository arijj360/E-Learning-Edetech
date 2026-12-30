package esprit.tn.certificationservice.repositories;

import esprit.tn.certificationservice.entities.Attestation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AttestationPdfRepository extends JpaRepository<Attestation, Long> {
    Optional<Attestation> findFirstByReference(String reference);
}
