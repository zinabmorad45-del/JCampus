package jcompus.dao;

import java.sql.SQLException;
import java.util.List;

public interface GroupeEtudiantDAO {
    void addEtudiant(Long idGroupe, Long idEtudiant) throws SQLException;
    void removeEtudiant(Long idGroupe, Long idEtudiant) throws SQLException;
    List<Long> findEtudiantIdsByGroupe(Long idGroupe) throws SQLException;
    boolean existsEtudiantInGroupe(Long idGroupe, Long idEtudiant) throws SQLException;
}
