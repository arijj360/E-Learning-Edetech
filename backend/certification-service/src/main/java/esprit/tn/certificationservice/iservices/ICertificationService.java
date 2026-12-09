package esprit.tn.certificationservice.iservices;

import esprit.tn.certificationservice.entities.Certification;
import java.util.List;

public interface ICertificationService {
    Certification create(Certification certification);
    List<Certification> getAll();
    Certification getById(Long id);
    Certification getByCode(String code);
    Certification update(Long id, Certification certification);
    void delete(Long id);
}
