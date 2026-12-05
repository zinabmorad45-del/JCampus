package jcompus.dao;

import jcompus.model.Groupe;
import java.sql.SQLException;
import java.util.List;

public interface GroupeDAO extends GenericDAO<Groupe, Long> {
    List<Groupe> findByModuleId(Long moduleId) throws SQLException;
    List<Groupe> findByEnseignantId(Long enseignantId) throws SQLException;
    void affecterEnseignant(Long groupeId, Long enseignantId) throws SQLException;
    void inscrireEtudiant(Long groupeId, Long etudiantId) throws SQLException;
    int countEtudiantsInGroupe(Long groupeId) throws SQLException;
}