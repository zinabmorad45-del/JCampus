package jcompus.dao;

import jcompus.model.Evaluation;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EvaluationDAO extends GenericDAO<Evaluation, Long> {
    List<Evaluation> findByModuleId(Long moduleId) throws SQLException;
    void verrouiller(Long evaluationId, boolean verrouillee) throws SQLException;

    /** Date limite de dépôt des notes (calendrier de l'année du semestre du module), si elle existe. */
    Optional<LocalDate> findDateLimiteDepotNotes(Long evaluationId) throws SQLException;
}