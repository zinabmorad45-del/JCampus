package jcompus.dao;

import jcompus.model.Absence;
import java.sql.SQLException;
import java.util.List;

public interface AbsenceDAO extends GenericDAO<Absence, Long> {
    List<Absence> findByEtudiantId(Long etudiantId) throws SQLException;
    List<Absence> findBySeanceId(Long seanceId) throws SQLException;
    void marquerJustifiee(Long absenceId, boolean justifiee) throws SQLException;

}