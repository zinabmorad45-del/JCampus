package jcompus.dao;

import jcompus.model.Role;
import jcompus.model.enums.RoleType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Implémentation JDBC de RoleDAO.
 * Tables : role (id, nom) et role_permission (role_id, permission).
 * mapRow construit le rôle seul ; les permissions sont chargées ensuite
 * par chargerPermissions() (une requête par rôle, il n'y en a que 4).
 */
public class RoleDAOImpl extends AbstractJdbcDAO<Role, Long> implements RoleDAO {

    // ------------------------------------------------------------------
    // GenericDAO
    // ------------------------------------------------------------------

    @Override
    public Role save(Role role) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // transaction : le rôle et ses permissions ensemble
            try {
                Long id;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO role (nom) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, role.getNom().name());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Échec de l'insertion du rôle : aucune clé générée.");
                        }
                        id = keys.getLong(1);
                    }
                }
                role.setIdRole(id);
                insererPermissions(conn, id, role.getPermissions());
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return role;
    }

    @Override
    public void update(Role role) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE role SET nom = ? WHERE id = ?")) {
                    ps.setString(1, role.getNom().name());
                    ps.setLong(2, role.getIdRole());
                    ps.executeUpdate();
                }
                // On remplace l'ensemble des permissions par celles de l'objet
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM role_permission WHERE role_id = ?")) {
                    ps.setLong(1, role.getIdRole());
                    ps.executeUpdate();
                }
                insererPermissions(conn, role.getIdRole(), role.getPermissions());
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        // role_permission est supprimé en cascade ; échoue si des utilisateurs ont ce rôle
        executeUpdate("DELETE FROM role WHERE id = ?", id);
    }

    @Override
    public Optional<Role> findById(Long id) throws SQLException {
        Optional<Role> role = queryForObject("SELECT id, nom FROM role WHERE id = ?", id);
        if (role.isPresent()) {
            chargerPermissions(role.get());
        }
        return role;
    }

    @Override
    public List<Role> findAll() throws SQLException {
        List<Role> roles = queryForList("SELECT id, nom FROM role ORDER BY id");
        for (Role role : roles) {
            chargerPermissions(role);
        }
        return roles;
    }

    // ------------------------------------------------------------------
    // Méthodes spécifiques à RoleDAO
    // ------------------------------------------------------------------

    @Override
    public Optional<Role> findByNom(RoleType roleType) throws SQLException {
        Optional<Role> role = queryForObject("SELECT id, nom FROM role WHERE nom = ?", roleType.name());
        if (role.isPresent()) {
            chargerPermissions(role.get());
        }
        return role;
    }

    @Override
    public void ajouterPermission(Long roleId, String permission) throws SQLException {
        // ON CONFLICT DO NOTHING : ajouter deux fois la même permission ne provoque pas d'erreur
        executeUpdate("INSERT INTO role_permission (role_id, permission) VALUES (?, ?) "
                + "ON CONFLICT DO NOTHING", roleId, permission);
    }

    @Override
    public void retirerPermission(Long roleId, String permission) throws SQLException {
        executeUpdate("DELETE FROM role_permission WHERE role_id = ? AND permission = ?", roleId, permission);
    }

    // ------------------------------------------------------------------
    // Conversion ligne SQL -> objet Java
    // ------------------------------------------------------------------

    @Override
    protected Role mapRow(ResultSet rs) throws SQLException {
        return new Role(rs.getLong("id"), RoleType.valueOf(rs.getString("nom")));
    }

    // ------------------------------------------------------------------
    // Utilitaires privés
    // ------------------------------------------------------------------

    private void chargerPermissions(Role role) throws SQLException {
        Set<String> permissions = new HashSet<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT permission FROM role_permission WHERE role_id = ?")) {
            ps.setLong(1, role.getIdRole());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    permissions.add(rs.getString("permission"));
                }
            }
        }
        role.setPermissions(permissions);
    }

    private void insererPermissions(Connection conn, Long roleId, Set<String> permissions) throws SQLException {
        if (permissions == null || permissions.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO role_permission (role_id, permission) VALUES (?, ?)")) {
            for (String permission : permissions) {
                ps.setLong(1, roleId);
                ps.setString(2, permission);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
