package tn.esprit.spring.examcontentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.Grid;

import java.util.List;

public interface GridRepository extends JpaRepository<Grid, Long> {

    @Query("""
            select g from Grid g
            where (:level is null or g.level = :level)
              and (:language is null or lower(g.language) = lower(:language))
            order by g.id""")
    List<Grid> search(@Param("level") CEFRLevel level, @Param("language") String language);

    @Query("select g from Grid g join g.criteria c where c.id = :criterionId")
    List<Grid> findByCriterionId(@Param("criterionId") Long criterionId);
}
