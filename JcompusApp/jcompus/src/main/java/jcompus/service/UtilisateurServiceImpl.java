package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.dao.NotificationDAO;
import jcompus.dao.RoleDAO;
import jcompus.dao.UtilisateurDAO;
import jcompus.exception.JcompusException;
import jcompus.model.Administrateur;
import jcompus.model.Enseignant;
import jcompus.model.Etudiant;
import jcompus.model.Notification;
import jcompus.model.Responsable;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import static jcompus.service.Verifications.emailValide;
import static jcompus.service.Verifications.estVide;
import static jcompus.service.Verifications.normaliserEmail;

/**
 * Gestion des comptes par l'administrateur : création, rôles, permissions, notifications.
 *
 * Pas de @Auditable sur creerCompte() : AuditProxyFactory afficherait le mot de passe initial en clair.
 */
public class UtilisateurServiceImpl implements UtilisateurService {

    private static final int LONGUEUR_MIN_MDP = 8;

    private final UtilisateurDAO utilisateurDAO;
    private final RoleDAO roleDAO;
    private final NotificationDAO notificationDAO;

    public UtilisateurServiceImpl(UtilisateurDAO utilisateurDAO, RoleDAO roleDAO, NotificationDAO notificationDAO) {
        this.utilisateurDAO = utilisateurDAO;
        this.roleDAO = roleDAO;
        this.notificationDAO = notificationDAO;
    }

    // ------------------------------------------------------------------
    // Comptes
    // ------------------------------------------------------------------

    @Override
    public Utilisateur creerCompte(Utilisateur utilisateur, String motDePasseInitial) throws JcompusException {
        if (utilisateur == null) {
            throw new JcompusException("Aucun utilisateur à créer.");
        }
        if (estVide(utilisateur.getNom()) || estVide(utilisateur.getPrenom())) {
            throw new JcompusException("Le nom et le prénom sont obligatoires.");
        }
        if (!emailValide(utilisateur.getEmail())) {
            throw new JcompusException("L'adresse email est invalide.");
        }
        if (estVide(motDePasseInitial) || motDePasseInitial.length() < LONGUEUR_MIN_MDP) {
            throw new JcompusException("Le mot de passe initial doit contenir au moins "
                    + LONGUEUR_MIN_MDP + " caractères.");
        }
        try {
            String email = normaliserEmail(utilisateur.getEmail());
            if (utilisateurDAO.findByEmail(email).isPresent()) {
                throw new JcompusException("Un compte existe déjà avec l'email " + email + ".");
            }

            utilisateur.setNom(utilisateur.getNom().trim());
            utilisateur.setPrenom(utilisateur.getPrenom().trim());
            utilisateur.setEmail(email);
            utilisateur.setRole(resoudreRole(utilisateur));
            utilisateur.setMotDePasseHash(PasswordHasher.hash(motDePasseInitial));
            utilisateur.setActif(true);
            return utilisateurDAO.save(utilisateur);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Auditable(action = "ATTRIBUTION_ROLE")
    @Override
    public void attribuerRole(Long utilisateurId, RoleType roleType) throws JcompusException {
        if (utilisateurId == null || roleType == null) {
            throw new JcompusException("L'utilisateur et le rôle sont obligatoires.");
        }
        try {
            Utilisateur utilisateur = chargerUtilisateur(utilisateurId);
            Role nouveauRole = roleDAO.findByNom(roleType)
                    .orElseThrow(() -> new JcompusException("Le rôle " + roleType + " n'existe pas."));

            if (utilisateur.getRole() != null && utilisateur.getRole().getNom() == roleType) {
                return; // il a déjà ce rôle
            }
            verifierPasDernierAdminActif(utilisateur);

            utilisateur.setRole(nouveauRole);
            utilisateurDAO.update(utilisateur);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }
    @Auditable(action = "ACTIVATION_COMPTE")
    @Override
    public void activerCompte(Long utilisateurId) throws JcompusException {
        if (utilisateurId == null) {
            throw new JcompusException("Utilisateur invalide : identifiant manquant.");
        }
        try {
            Utilisateur utilisateur = chargerUtilisateur(utilisateurId);
            if (utilisateur.isActif()) {
                return; // déjà actif
            }
            utilisateurDAO.setActif(utilisateurId, true);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }
    @Auditable(action = "DESACTIVATION_COMPTE")
    @Override
    public void desactiverCompte(Long utilisateurId) throws JcompusException {
        if (utilisateurId == null) {
            throw new JcompusException("Utilisateur invalide : identifiant manquant.");
        }
        try {
            Utilisateur utilisateur = chargerUtilisateur(utilisateurId);
            if (!utilisateur.isActif()) {
                return; // déjà désactivé
            }
            verifierPasDernierAdminActif(utilisateur);
            utilisateurDAO.setActif(utilisateurId, false);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public List<Utilisateur> listerParRole(RoleType roleType) throws JcompusException {
        if (roleType == null) {
            throw new JcompusException("Le rôle est obligatoire.");
        }
        try {
            return utilisateurDAO.findByRole(roleType);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Rôles et permissions
    // ------------------------------------------------------------------

    @Auditable(action = "AJOUT_PERMISSION")
    @Override
    public void ajouterPermission(Long roleId, String permission) throws JcompusException {
        String valeur = normaliserPermission(permission);
        try {
            verifierRoleExiste(roleId);
            roleDAO.ajouterPermission(roleId, valeur);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Auditable(action = "RETRAIT_PERMISSION")
    @Override
    public void retirerPermission(Long roleId, String permission) throws JcompusException {
        String valeur = normaliserPermission(permission);
        try {
            verifierRoleExiste(roleId);
            roleDAO.retirerPermission(roleId, valeur);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public List<Role> listerRoles() throws JcompusException {
        try {
            return roleDAO.findAll();
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------

    @Override
    public void envoyerNotification(Long utilisateurId, String message) throws JcompusException {
        if (utilisateurId == null) {
            throw new JcompusException("Destinataire invalide : identifiant manquant.");
        }
        if (estVide(message)) {
            throw new JcompusException("Le message de la notification est vide.");
        }
        try {
            chargerUtilisateur(utilisateurId); // vérifie que le destinataire existe
            Notification notification = notificationDAO.save(new Notification(utilisateurId, message.trim()));
            // Les écrans abonnés au bus se rafraîchissent automatiquement
            JcompusEventBus.getInstance().publish(
                    new JcompusEvent("NOTIFICATION", notification.getMessage(), utilisateurId));
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public List<Notification> getNotificationsUtilisateur(Long utilisateurId) throws JcompusException {
        if (utilisateurId == null) {
            throw new JcompusException("Utilisateur invalide : identifiant manquant.");
        }
        try {
            return notificationDAO.findByUtilisateurId(utilisateurId);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public void marquerNotificationLue(Long notificationId) throws JcompusException {
        if (notificationId == null) {
            throw new JcompusException("Notification invalide : identifiant manquant.");
        }
        try {
            if (notificationDAO.findById(notificationId).isEmpty()) {
                throw new JcompusException("Notification introuvable (id=" + notificationId + ").");
            }
            notificationDAO.marquerCommeLue(notificationId);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Utilitaires privés
    // ------------------------------------------------------------------

    private Utilisateur chargerUtilisateur(Long id) throws SQLException, JcompusException {
        return utilisateurDAO.findById(id)
                .orElseThrow(() -> new JcompusException("Utilisateur introuvable (id=" + id + ")."));
    }

    private void verifierRoleExiste(Long roleId) throws SQLException, JcompusException {
        if (roleId == null) {
            throw new JcompusException("Rôle invalide : identifiant manquant.");
        }
        if (roleDAO.findById(roleId).isEmpty()) {
            throw new JcompusException("Rôle introuvable (id=" + roleId + ").");
        }
    }

    /** Les permissions de la base sont en MAJUSCULES_AVEC_UNDERSCORES (ex. GESTION_COMPTES). */
    private String normaliserPermission(String permission) throws JcompusException {
        if (estVide(permission)) {
            throw new JcompusException("La permission est obligatoire.");
        }
        String valeur = permission.trim().toUpperCase(Locale.ROOT);
        if (valeur.chars().anyMatch(Character::isWhitespace)) {
            throw new JcompusException("Une permission ne doit pas contenir d'espace (ex. GESTION_COMPTES).");
        }
        return valeur;
    }

    /** Sans rôle précisé, on déduit le rôle du type de l'utilisateur (Etudiant, Enseignant, ...). */
    private Role resoudreRole(Utilisateur utilisateur) throws SQLException, JcompusException {
        final RoleType type = (utilisateur.getRole() != null && utilisateur.getRole().getNom() != null)
                ? utilisateur.getRole().getNom()
                : roleParDefaut(utilisateur);
        return roleDAO.findByNom(type)
                .orElseThrow(() -> new JcompusException("Le rôle " + type + " n'existe pas en base."));
    }

    private RoleType roleParDefaut(Utilisateur utilisateur) throws JcompusException {
        if (utilisateur instanceof Administrateur) return RoleType.ADMIN;
        if (utilisateur instanceof Responsable) return RoleType.RESPONSABLE;
        if (utilisateur instanceof Enseignant) return RoleType.ENSEIGNANT;
        if (utilisateur instanceof Etudiant) return RoleType.ETUDIANT;
        throw new JcompusException("Type d'utilisateur non géré : " + utilisateur.getClass().getSimpleName());
    }

    /** Règle de sécurité : on ne peut pas retirer ou désactiver le dernier administrateur actif. */
    private void verifierPasDernierAdminActif(Utilisateur utilisateur) throws SQLException, JcompusException {
        boolean estAdminActif = utilisateur.isActif()
                && utilisateur.getRole() != null
                && utilisateur.getRole().getNom() == RoleType.ADMIN;
        if (!estAdminActif) {
            return;
        }
        long autresAdminsActifs = utilisateurDAO.findByRole(RoleType.ADMIN).stream()
                .filter(Utilisateur::isActif)
                .filter(admin -> !admin.getId().equals(utilisateur.getId()))
                .count();
        if (autresAdminsActifs == 0) {
            throw new JcompusException("Opération refusée : c'est le dernier administrateur actif.");
        }
    }

    private JcompusException erreurTechnique(SQLException e) {
        return new JcompusException("Erreur technique lors de l'accès aux données.", e);
    }
}