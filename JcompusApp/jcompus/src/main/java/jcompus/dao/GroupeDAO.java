package jcompus.dao;

import jcompus.model.Groupe;
import jcompus.model.enums.TypeGroupe;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface GroupeDAO extends GenericDAO<Groupe, Long> {
    List<Groupe> findByModule(Long idModule) throws SQLException;
    Optional<Groupe> findByCode(String codeGroupe) throws SQLException;
    List<Groupe> findByEnseignant(Long idEnseignant) throws SQLException;
    int countEtudiants(Long idGroupe) throws SQLException;
    int countEtudiantsInGroupe(Long groupeId) throws SQLException;
}
