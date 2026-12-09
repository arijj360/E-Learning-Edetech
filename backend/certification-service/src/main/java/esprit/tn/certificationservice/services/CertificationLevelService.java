package esprit.tn.certificationservice.services;

import esprit.tn.certificationservice.entities.CertificationLevel;
import esprit.tn.certificationservice.entities.Certification;
import esprit.tn.certificationservice.exceptions.ResourceNotFoundException;
import esprit.tn.certificationservice.iservices.ICertificationLevelService;
import esprit.tn.certificationservice.repositories.CertificationLevelRepository;
import esprit.tn.certificationservice.repositories.CertificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CertificationLevelService implements ICertificationLevelService {

    private final CertificationLevelRepository levelRepository;
    private final CertificationRepository certificationRepository;

    /** Rétablit les liens enfant -> parent (perdus à la désérialisation à cause de @JsonBackReference). */
    static void linkChildren(CertificationLevel level) {
        if (level.getThresholds() == null) level.setThresholds(new ArrayList<>());
        level.getThresholds().forEach(t -> t.setCertificationLevel(level));
        if (level.getFormat() != null) {
            if (level.getFormat().getParts() == null) level.getFormat().setParts(new ArrayList<>());
            level.getFormat().getParts().forEach(p -> p.setFormatSpec(level.getFormat()));
        }
    }

    @Override
    @Transactional
    public CertificationLevel create(Long certificationId, CertificationLevel level) {
        Certification cert = certificationRepository.findById(certificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : " + certificationId));
        level.setId(null);
        level.setCertification(cert);
        linkChildren(level);
        return levelRepository.save(level);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CertificationLevel> getByCertification(Long certificationId) {
        if (!certificationRepository.existsById(certificationId)) {
            throw new ResourceNotFoundException("Certification introuvable : " + certificationId);
        }
        return levelRepository.findByCertificationId(certificationId);
    }

    @Override
    @Transactional(readOnly = true)
    public CertificationLevel getById(Long id) {
        return levelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Niveau introuvable : " + id));
    }

    @Override
    @Transactional
    public CertificationLevel update(Long id, CertificationLevel data) {
        CertificationLevel existing = getById(id);
        existing.setCecrLevel(data.getCecrLevel());
        existing.setPassingScore(data.getPassingScore());

        // remplacement du format (orphanRemoval supprime l'ancien)
        existing.setFormat(data.getFormat());

        // remplacement des seuils
        existing.getThresholds().clear();
        if (data.getThresholds() != null) existing.getThresholds().addAll(data.getThresholds());

        linkChildren(existing);
        return levelRepository.save(existing);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        levelRepository.delete(getById(id));
    }
}
