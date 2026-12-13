package jcompus.dao;

import jcompus.model.HistoriqueProgramme;
import java.sql.SQLException;
import java.util.List;

public interface HistoriqueProgrammeDAO extends GenericDAO<HistoriqueProgramme, Long> {
    List<HistoriqueProgramme> findByFormation(Long idFormation) throws SQLException;
    List<HistoriqueProgramme> findByAnnee(String annee) throws SQLException;
}
