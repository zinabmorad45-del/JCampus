package jcompus.dao;

import jcompus.model.HistoriqueProgramme;
import java.sql.SQLException;
import java.util.List;

public interface HistoriqueProgrammeDAO extends GenericDAO<HistoriqueProgramme, Long> {
    List<HistoriqueProgramme> findByFormationId(Long formationId) throws SQLException;
}