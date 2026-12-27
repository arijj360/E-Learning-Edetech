package esprit.tn.certificationservice.services;

import esprit.tn.certificationservice.entities.Attestation;
import esprit.tn.certificationservice.entities.Certification;
import esprit.tn.certificationservice.exceptions.ResourceNotFoundException;
import esprit.tn.certificationservice.iservices.IAttestationService;
import esprit.tn.certificationservice.producer.AttestationProducer;
import esprit.tn.certificationservice.repositories.AttestationRepository;
import esprit.tn.certificationservice.repositories.CertificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttestationService implements IAttestationService {

    private final AttestationRepository repository;
    private final CertificationRepository certificationRepository;
    private final AttestationProducer attestationProducer;

    private void linkDetails(Attestation a) {
        if (a.getDetails() == null) a.setDetails(new ArrayList<>());
        a.getDetails().forEach(d -> d.setAttestation(a));
    }

    @Override
    @Transactional
    public Attestation create(Long certificationId, Attestation attestation) {
        Certification cert = certificationRepository.findById(certificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : " + certificationId));
        attestation.setId(null);
        attestation.setCertification(cert);
        if (attestation.getReference() == null || attestation.getReference().isBlank()) {
            attestation.setReference("ATT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        } else if (repository.findByReference(attestation.getReference()).isPresent()) {
            throw new IllegalArgumentException("Référence déjà utilisée : " + attestation.getReference());
        }
        if (attestation.getIssuedAt() == null) attestation.setIssuedAt(LocalDateTime.now());
        linkDetails(attestation);

        Attestation saved = repository.save(attestation);
        attestationProducer.envoyerNotification(
                "Attestation " + saved.getReference()
                        + " délivrée à l'utilisateur " + saved.getUserKeycloakId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attestation> getAll() { return repository.findAll(); }

    @Override
    @Transactional(readOnly = true)
    public Attestation getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attestation introuvable : " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Attestation getByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Attestation introuvable : " + reference));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attestation> getByUser(String userKeycloakId) {
        return repository.findByUserKeycloakId(userKeycloakId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attestation> getByCertification(Long certificationId) {
        return repository.findByCertificationId(certificationId);
    }

    @Override
    @Transactional
    public Attestation update(Long id, Attestation data) {
        Attestation existing = getById(id);
        existing.setUserKeycloakId(data.getUserKeycloakId());
        existing.setSimulationId(data.getSimulationId());
        existing.setCecrLevel(data.getCecrLevel());
        existing.setGlobalScore(data.getGlobalScore());
        if (data.getIssuedAt() != null) existing.setIssuedAt(data.getIssuedAt());

        existing.getDetails().clear();
        if (data.getDetails() != null) existing.getDetails().addAll(data.getDetails());
        linkDetails(existing);
        return repository.save(existing);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }
}
