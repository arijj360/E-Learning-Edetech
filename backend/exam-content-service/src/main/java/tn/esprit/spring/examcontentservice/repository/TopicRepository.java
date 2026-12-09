package tn.esprit.spring.examcontentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.entity.Topic;

import java.util.List;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    /** Filtre optionnel : un parametre null n'est pas applique. */
    @Query("""
            select t from Topic t
            where (:level is null or t.level = :level)
              and (:language is null or lower(t.language) = lower(:language))
              and (:format is null or t.format = :format)
            order by t.id""")
    List<Topic> search(@Param("level") CEFRLevel level,
                       @Param("language") String language,
                       @Param("format") ExamFormat format);
}
