package jcompus.dao;

import jcompus.model.CalendrierUniversitaire;
import java.sql.SQLException;
import java.util.Optional;

public interface CalendrierUniversitaireDAO extends GenericDAO<CalendrierUniversitaire, Long> {
    Optional<CalendrierUniversitaire> findByAnneeUniversitaire(String anneeUniversitaire) throws SQLException;
}