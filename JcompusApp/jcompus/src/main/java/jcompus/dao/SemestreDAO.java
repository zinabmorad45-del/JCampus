package jcompus.dao;

import jcompus.model.Semestre;
import java.sql.SQLException;
import java.util.List;

public interface SemestreDAO extends GenericDAO<Semestre, Long> {
    List<Semestre> findByNiveauId(Long niveauId) throws SQLException;
}