package jcompus.dao;

import jcompus.model.JustificatifAbsence;
import jcompus.model.enums.StatutDemande;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface JustificatifAbsenceDAO extends GenericDAO<JustificatifAbsence, Long> {
    Optional<JustificatifAbsence> findByAbsenceId(Long absenceId) throws SQLException;
    List<JustificatifAbsence> findByStatut(StatutDemande statut) throws SQLException;
    void updateStatut(Long justificatifId, StatutDemande statut) throws SQLException;

}