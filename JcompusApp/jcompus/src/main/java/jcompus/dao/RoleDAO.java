package jcompus.dao;

import jcompus.model.Role;
import jcompus.model.enums.RoleType;
import java.sql.SQLException;
import java.util.Optional;

public interface RoleDAO extends GenericDAO<Role, Long> {
    Optional<Role> findByNom(RoleType roleType) throws SQLException;
    void ajouterPermission(Long roleId, String permission) throws SQLException;
    void retirerPermission(Long roleId, String permission) throws SQLException;
}