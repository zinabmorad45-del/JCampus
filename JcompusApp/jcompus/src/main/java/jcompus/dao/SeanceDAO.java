package jcompus.dao;

import jcompus.model.Seance;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface SeanceDAO extends GenericDAO<Seance, Long> {
    List<Seance> findByModuleId(Long moduleId) throws SQLException;
    List<Seance> findByGroupeId(Long groupeId) throws SQLException;
    List<Seance> findByEnseignantId(Long enseignantId) throws SQLException;
    List<Seance> findByEtudiantId(Long etudiantId) throws SQLException;

    // Vérification des conflits horaires salle/prof/groupe (DS 2)
    boolean existeConflitHoraire(Long salleId, Long enseignantId, Long groupeId,
                                 LocalDate date, LocalTime heureDebut, LocalTime heureFin,
                                 Long excludeSeanceId) throws SQLException;

    List<Seance> findBySalleId(Long salleId) throws SQLException;
}