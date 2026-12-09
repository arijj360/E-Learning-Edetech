package esprit.tn.certificationservice.services;

import esprit.tn.certificationservice.entities.Certification;
import esprit.tn.certificationservice.exceptions.ResourceNotFoundException;
import esprit.tn.certificationservice.iservices.ICertificationService;
import esprit.tn.certificationservice.repositories.CertificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CertificationService implements ICertificationService {

    private final CertificationRepository repository;

    @Override
    @Transactional
    public Certification create(Certification certification) {
        if (repository.existsByCode(certification.getCode())) {
            throw new IllegalArgumentException("Une certification avec le code "
                    + certification.getCode() + " existe déjà");
        }
        if (certification.getLevels() != null) {
            certification.getLevels().forEach(l -> {
                l.setCertification(certification);
                CertificationLevelService.linkChildren(l);
            });
        }
        return repository.save(certification);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Certification> getAll() { return repository.findAll(); }

    @Override
    @Transactional(readOnly = true)
    public Certification getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Certification getByCode(String code) {
        return repository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Certification introuvable : " + code));
    }

    @Override
    @Transactional
    public Certification update(Long id, Certification data) {
        Certification existing = getById(id);
        if (!existing.getCode().equals(data.getCode()) && repository.existsByCode(data.getCode())) {
            throw new IllegalArgumentException("Le code " + data.getCode() + " est déjà utilisé");
        }
        existing.setCode(data.getCode());
        existing.setName(data.getName());
        existing.setOrganization(data.getOrganization());
        existing.setLanguage(data.getLanguage());
        return repository.save(existing);   // les niveaux se gèrent via /levels
    }

    @Override
    @Transactional
    public void delete(Long id) {
        repository.delete(getById(id));
    }
}
