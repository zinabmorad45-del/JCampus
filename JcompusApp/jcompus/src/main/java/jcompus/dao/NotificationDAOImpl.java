package jcompus.dao;

import jcompus.model.Notification;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation JDBC de NotificationDAO.
 * Table : notification (id, utilisateur_id, message, date_envoi, lue).
 */
public class NotificationDAOImpl extends AbstractJdbcDAO<Notification, Long> implements NotificationDAO {

    @Override
    public Notification save(Notification notification) throws SQLException {
        LocalDateTime dateEnvoi = (notification.getDateEnvoi() != null)
                ? notification.getDateEnvoi()
                : LocalDateTime.now();
        Long id = executeInsertAndReturnId(
                "INSERT INTO notification (utilisateur_id, message, date_envoi, lue) VALUES (?, ?, ?, ?)",
                notification.getUtilisateurId(),
                notification.getMessage(),
                Timestamp.valueOf(dateEnvoi),
                notification.isLue());
        notification.setId(id);
        notification.setDateEnvoi(dateEnvoi);
        return notification;
    }

    @Override
    public void update(Notification notification) throws SQLException {
        executeUpdate("UPDATE notification SET message = ?, lue = ? WHERE id = ?",
                notification.getMessage(), notification.isLue(), notification.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM notification WHERE id = ?", id);
    }

    @Override
    public Optional<Notification> findById(Long id) throws SQLException {
        return queryForObject("SELECT * FROM notification WHERE id = ?", id);
    }

    @Override
    public List<Notification> findAll() throws SQLException {
        return queryForList("SELECT * FROM notification ORDER BY date_envoi DESC");
    }

    @Override
    public List<Notification> findByUtilisateurId(Long utilisateurId) throws SQLException {
        // Les plus récentes en premier
        return queryForList("SELECT * FROM notification WHERE utilisateur_id = ? "
                + "ORDER BY date_envoi DESC, id DESC", utilisateurId);
    }

    @Override
    public void marquerCommeLue(Long notificationId) throws SQLException {
        executeUpdate("UPDATE notification SET lue = TRUE WHERE id = ?", notificationId);
    }

    @Override
    protected Notification mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("date_envoi");
        return new Notification(
                rs.getLong("id"),
                rs.getLong("utilisateur_id"),
                rs.getString("message"),
                (ts != null) ? ts.toLocalDateTime() : null,
                rs.getBoolean("lue"));
    }
}