package jcompus.dao;

import jcompus.model.Evaluation;
import java.sql.SQLException;
import java.util.List;

public interface EvaluationDAO extends GenericDAO<Evaluation, Long> {
    List<Evaluation> findByModuleId(Long moduleId) throws SQLException;
    void verrouiller(Long evaluationId, boolean verrouillee) throws SQLException;
}