package esprit.tn.certificationservice.services;

import esprit.tn.certificationservice.entities.Certification;
import esprit.tn.certificationservice.entities.ReadinessReport;
import esprit.tn.certificationservice.exceptions.ResourceNotFoundException;
import esprit.tn.certificationservice.iservices.IReadinessReportService;
import esprit.tn.certificationservice.repositories.CertificationRepository;
import esprit.tn.certificationservice.repositories.ReadinessReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReadinessReportService implements IReadinessReportService {

    private final ReadinessReportRepository repository;
    private final CertificationRepository certificationRepository;

    @Override
    @Transactional
    public ReadinessReport create(Long certificationId, ReadinessReport report) {
        Certification cert = certificationRepository.findById(certificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : " + certificationId));
        report.setId(null);
        report.setCertification(cert);
        return repository.save(report);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadinessReport> getAll() { return repository.findAll(); }

    @Override
    @Transactional(readOnly = true)
    public ReadinessReport getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rapport introuvable : " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadinessReport> getByUser(String userKeycloakId) {
        return repository.findByUserKeycloakId(userKeycloakId);
    }

    @Override
    @Transactional
    public ReadinessReport update(Long id, ReadinessReport data) {
        ReadinessReport existing = getById(id);
        existing.setUserKeycloakId(data.getUserKeycloakId());
        existing.setGlobalGap(data.getGlobalGap());
        existing.setReadinessPercent(data.getReadinessPercent());
        existing.setStatus(data.getStatus());
        return repository.save(existing);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }
}
