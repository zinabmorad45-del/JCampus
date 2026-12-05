package jcompus.dao;

import jcompus.model.Notification;
import java.sql.SQLException;
import java.util.List;

public interface NotificationDAO extends GenericDAO<Notification, Long> {
    List<Notification> findByUtilisateurId(Long utilisateurId) throws SQLException;
    void marquerCommeLue(Long notificationId) throws SQLException;
}