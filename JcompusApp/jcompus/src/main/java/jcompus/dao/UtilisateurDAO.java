package jcompus.dao;

import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UtilisateurDAO extends GenericDAO<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email) throws SQLException;
    List<Utilisateur> findByRole(RoleType roleType) throws SQLException;
    void setActif(Long utilisateurId, boolean actif) throws SQLException;
}