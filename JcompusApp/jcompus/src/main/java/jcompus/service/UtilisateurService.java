package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.Notification;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import java.util.List;

public interface UtilisateurService {
    Utilisateur creerCompte(Utilisateur utilisateur, String motDePasseInitial) throws JcompusException;
    void attribuerRole(Long utilisateurId, RoleType roleType) throws JcompusException;
    void desactiverCompte(Long utilisateurId) throws JcompusException;
    List<Utilisateur> listerParRole(RoleType roleType) throws JcompusException;

    void activerCompte(Long utilisateurId) throws JcompusException;
    // Permissions & Notifications
    void ajouterPermission(Long roleId, String permission) throws JcompusException;
    void retirerPermission(Long roleId, String permission) throws JcompusException;
    List<Role> listerRoles() throws JcompusException;
    void envoyerNotification(Long utilisateurId, String message) throws JcompusException;
    List<Notification> getNotificationsUtilisateur(Long utilisateurId) throws JcompusException;
    void marquerNotificationLue(Long notificationId) throws JcompusException;
}