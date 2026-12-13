package jcompus.dao;

import jcompus.model.UniteEnseignement;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UniteEnseignementDAO extends GenericDAO<UniteEnseignement, Long> {
    List<UniteEnseignement> findBySemestre(Long idSemestre) throws SQLException;
    Optional<UniteEnseignement> findByCode(String code) throws SQLException;
}
