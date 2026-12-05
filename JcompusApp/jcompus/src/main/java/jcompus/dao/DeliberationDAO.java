package jcompus.dao;

import jcompus.model.Deliberation;
import java.sql.SQLException;
import java.util.Optional;

public interface DeliberationDAO extends GenericDAO<Deliberation, Long> {
    Optional<Deliberation> findByEtudiantAndAnnee(Long etudiantId, String anneeUniversitaire) throws SQLException;
}